package kh.evion.charge.charger;

import java.io.StringReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.HttpClientErrorException;

import kh.evion.charge.station.StationImportService;
import kh.evion.charge.model.vo.StationPage;
import kh.evion.charge.station.StationAPIService;

@Service
public class ChargerImportService {

    private final StationAPIService stationAPIService;
    private final ChargerSaveService chargerSaveService;
    private final StationImportService stationImportService;

    public ChargerImportService(
            StationAPIService stationAPIService,
            ChargerSaveService chargerSaveService,
            StationImportService stationImportService) {

        this.stationAPIService = stationAPIService;
        this.chargerSaveService = chargerSaveService;
        this.stationImportService = stationImportService;
    }
    // 동일 API 페이지의 충전소와 충전기 정보
    private record ImportPage(
            StationPage stationPage,
            ChargerPage chargerPage
    ) {
    }
    // API XML 문자열을 ChargerPage로 변환
    public ChargerPage parseChargerPage(String xmlData) {

        List<Charger> chargers = new ArrayList<>();

        try {
            DocumentBuilderFactory factory =
                    DocumentBuilderFactory.newInstance();

            // 외부 XML 엔티티 사용 방지
            factory.setFeature(
                "http://apache.org/xml/features/disallow-doctype-decl",
                true
            );

            factory.setFeature(
                XMLConstants.FEATURE_SECURE_PROCESSING,
                true
            );

            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

            DocumentBuilder builder =
                    factory.newDocumentBuilder();

            Document document = builder.parse(
                new InputSource(new StringReader(xmlData))
            );

            // API 응답 코드 검사
            String resultCode = getText(
                document.getDocumentElement(), "resultCode"
            );

            if (!"00".equals(resultCode)) {
                throw new IllegalStateException(
                    "충전기 API 응답 오류: " + resultCode
                );
            }

            // ===== 수정 1: totalCount 추출 =====

            String totalCountText = getText(
                document.getDocumentElement(), "totalCount"
            );

            if (totalCountText.isBlank()) {
                throw new IllegalStateException(
                    "API 응답에 totalCount가 없습니다."
                );
            }

            int totalCount = Integer.parseInt(totalCountText);

            if (totalCount < 0) {
                throw new IllegalStateException(
                    "잘못된 totalCount: " + totalCount
                );
            }

            System.out.println(
                "API 전체 데이터 수: " + totalCount
            );

            // XML에서 item 목록 추출
            NodeList items =
                    document.getElementsByTagName("item");

            int skipped = 0;

            for (int i = 0; i < items.getLength(); i++) {

                Element item = (Element) items.item(i);

                String statId = getText(item, "statId");
                String chgerId = getText(item, "chgerId");

                // 충전기 식별자 검증
                if (statId.isBlank() || chgerId.isBlank()
                        || statId.length() > 8
                        || chgerId.length() > 2) {

                    skipped++;
                    continue;
                }

                Charger charger = new Charger();

                charger.setStatId(statId);
                charger.setChgerId(chgerId);

                charger.setChgerType(
                    getText(item, "chgerType")
                );

                charger.setLocation(
                    getText(item, "location")
                );

                charger.setMethod(
                    getText(item, "method")
                );

                charger.setInstallYear(
                    getText(item, "year")
                );

                charger.setFloorNum(
                    getText(item, "floorNum")
                );

                charger.setFloorType(
                    getText(item, "floorType")
                );

                charger.setOutputKw(
                    parseOutput(getText(item, "output"))
                );

                chargers.add(charger);
            }

            System.out.println(
                "API 수신 건수: " + items.getLength()
            );

            System.out.println(
                "충전기 변환 건수: " + chargers.size()
            );

            System.out.println(
                "식별자 오류 제외 건수: " + skipped
            );

            // ===== 수정 2: 반환 타입 변경 =====

            return new ChargerPage(chargers, totalCount);

        } catch (Exception e) {
            throw new IllegalStateException(
                "충전기 XML 파싱 실패", e
            );
        }
    }

    // ===== 수정 3: 기존 호출 코드와 호환 =====

    public List<Charger> parseChargers(String xmlData) {

        return parseChargerPage(xmlData).chargers();
    }

    // XML 태그의 텍스트 추출
    private String getText(Element element, String tagName) {

        NodeList nodes =
                element.getElementsByTagName(tagName);

        if (nodes.getLength() == 0) {
            return "";
        }

        String value = nodes.item(0).getTextContent();

        return value == null ? "" : value.trim();
    }

    // 충전용량 문자열 -> BigDecimal 변환
    private BigDecimal parseOutput(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return new BigDecimal(value);

        } catch (NumberFormatException e) {

            System.out.println(
                "충전용량 숫자 변환 불가: " + value
            );

            return null;
        }
    }
 // API 전체 데이터 수를 이용한 총 페이지 계산
    private int calculateTotalPages(int totalCount, int pageSize) {

        if (totalCount < 0 || pageSize <= 0) {
            throw new IllegalArgumentException(
                "전체 데이터 수 또는 페이지 크기가 올바르지 않습니다."
            );
        }

        return (int) (((long) totalCount + pageSize - 1) / pageSize);
    }
 // API 재시도 설정
    private static final int MAX_ATTEMPTS = 3;
    private static final long RETRY_DELAY_MS = 1000;
    private static final long REQUEST_INTERVAL_MS = 300;

    // API 호출 실패 시 재시도
    private ImportPage parseImportPageWithRetry(
            int pageNo, int pageSize) {

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

            try {
                // 1. API 한 번 호출
                String xmlData =
                        stationAPIService.getChargerInfo(
                                pageNo, pageSize
                        );

                // 2. 동일한 XML에서 충전소 정보 추출
                StationPage stationPage =
                        stationImportService.parseStationPage(
                                xmlData, pageNo, pageSize
                        );

                // 3. 동일한 XML에서 충전기 정보 추출
                ChargerPage chargerPage =
                        parseChargerPage(xmlData);

                // 4. 두 정보를 하나로 묶어서 반환
                return new ImportPage(stationPage, chargerPage);

            } catch (ResourceAccessException
                    | HttpServerErrorException
                    | HttpClientErrorException.TooManyRequests e) {

                if (attempt == MAX_ATTEMPTS) {
                    throw new IllegalStateException(
                            pageNo + "페이지 API 요청이 "
                            + MAX_ATTEMPTS + "회 실패했습니다.", e
                    );
                }

                System.out.println(
                        pageNo + "페이지 요청 실패. 재시도: "
                        + attempt + "/" + MAX_ATTEMPTS
                );

                sleepMillis(RETRY_DELAY_MS * attempt);
            }
        }

        throw new IllegalStateException("API 요청 실패");
    }

    // 다음 API 요청 전 대기
    private void waitBeforeNextRequest() {
        sleepMillis(REQUEST_INTERVAL_MS);
    }

    // 공통 대기 처리
    private void sleepMillis(long millis) {
        try {
            Thread.sleep(millis);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "충전기 수집 작업이 중단되었습니다.", e
            );
        }
    }
    
    // 페이지별 충전기 API 호출 및 DB 저장
    public int importChargerPages(
            int pageSize,
            int startPage,
            int maxPages) {

        // 1. 매개변수 유효성 검사
        if (pageSize < 10 || pageSize > 9999
                || startPage <= 0 || maxPages <= 0) {

            throw new IllegalArgumentException(
                "잘못된 페이지 요청 값"
            );
        }

        // 2. 시작 페이지 API 호출
        System.out.println(
            "API 요청 시작: " + startPage + "페이지"
        );

        ImportPage firstPage =
                parseImportPageWithRetry(
                    startPage, pageSize
                );

        // 3. 전체 페이지 수 계산
        int totalCount =
                firstPage.chargerPage().totalCount();

        int totalPages =
                calculateTotalPages(totalCount, pageSize);

        if (totalPages == 0 && startPage == 1) {

            System.out.println("저장할 데이터가 없습니다.");

            return 0;
        }

        // 4. 시작 페이지 범위 검사
        if (startPage > totalPages) {

            throw new IllegalArgumentException(
                "시작 페이지가 전체 페이지 수를 초과했습니다."
            );
        }

        // 5. 마지막 수집 페이지 계산
        int endPage = (int) Math.min(
            totalPages,
            (long) startPage + maxPages - 1
        );

        int totalSaved = 0;

        System.out.println("전체 데이터 수: " + totalCount);
        System.out.println("전체 페이지 수: " + totalPages);
        System.out.println("시작 페이지: " + startPage);
        System.out.println("종료 페이지: " + endPage);

        // 6. 페이지별 반복
        for (long currentPage = startPage;
                currentPage <= endPage;
                currentPage++) {

            int pageNo = (int) currentPage;

            System.out.println(
                "===== " + pageNo + "페이지 시작 ====="
            );

            ImportPage page;

            if (pageNo == startPage) {

                // 이미 요청한 첫 페이지 재사용
                page = firstPage;

            } else {

                // 다음 API 요청 전 대기
                waitBeforeNextRequest();

                // 충전소 및 충전기 정보 수집
                page = parseImportPageWithRetry(
                        pageNo, pageSize
                );
            }

            // 7. 충전기 목록 확인
            List<Charger> chargers =
                    page.chargerPage().chargers();

            if (chargers.isEmpty()) {

                throw new IllegalStateException(
                    "유효한 충전기 데이터가 없습니다. 페이지: "
                    + pageNo
                );
            }

            // 8. 충전소와 충전기 통합 저장
            int affectedRows =
                    chargerSaveService.saveStationAndChargers(
                        page.stationPage().stations(),
                        chargers
                    );

            // 9. 누적 저장 결과
            totalSaved += affectedRows;

            System.out.println(
                "저장 완료 페이지: " + pageNo
            );

            System.out.println(
                "누적 충전기 Batch 성공 처리 건수: "
                + totalSaved
            );
        }

        // 10. 최종 결과 반환
        System.out.println(
            "충전소 및 충전기 수집 작업 완료"
        );

        return totalSaved;
    }
}