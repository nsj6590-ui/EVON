package kh.evion.charge.station;

import java.io.StringReader;
import java.util.ArrayList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import kh.evion.charge.model.vo.Station;
import kh.evion.charge.model.vo.StationPage;
import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class StationImportService {
	private final StationAPIService stationAPIService;
	private final StationSaveService stationSaveService;
	// API 데이터 수신 및 XML 파싱
    public ArrayList<Station> parseStations() {

    	 return parseStationPage(1, 50).stations();
    }

    // 페이지별 API 데이터 수신 및 XML 파싱
 // 1. 기존 API 호출 및 XML 파싱 메서드
    public StationPage parseStationPage(
            int pageNo, int numOfRows) {

        String xmlData =
            stationAPIService.getChargerInfo(pageNo, numOfRows);

        return parseStationPage(xmlData, pageNo, numOfRows);
    }


    // 2. 이미 수신한 XML을 파싱하는 메서드
    public StationPage parseStationPage(
            String xmlData,
            int pageNo,
            int numOfRows) {

        ArrayList<Station> list = new ArrayList<>();

        try {

            // 1. XML 파서 생성
            DocumentBuilderFactory factory =
                    DocumentBuilderFactory.newInstance();

            // 외부 XML 보안 설정
            factory.setFeature(
                "http://apache.org/xml/features/disallow-doctype-decl",
                true
            );

            DocumentBuilder builder =
                    factory.newDocumentBuilder();

            //XML 문자열 파싱
            Document xmlDoc = builder.parse(
                new InputSource(new StringReader(xmlData))
            );

            // API 정상 응답 여부 확인
            String resultCode = getTagValue(
                xmlDoc.getDocumentElement(), "resultCode"
            );

            if (!"00".equals(resultCode)) {
                throw new IllegalStateException(
                    "API 응답 오류: " + resultCode
                );
            }
            // 전체 충전기 데이터 개수 추출
            String totalCountText = getTagValue(
                xmlDoc.getDocumentElement(), "totalCount"
            );

            int totalCount = Integer.parseInt(totalCountText);

            if (totalCount < 0) {
                throw new IllegalStateException(
                    "잘못된 전체 데이터 개수"
                );
            }

            System.out.println("전체 API 데이터: " + totalCount);

            //모든 item 요소 선택
            NodeList items =
                    xmlDoc.getElementsByTagName("item");
         // 현재 페이지에서 예상되는 데이터 개수 계산
            long offset = (long) (pageNo - 1) * numOfRows;

            long remainingCount = totalCount - offset;

            int expectedCount = (int) Math.max(
                0,
                Math.min(numOfRows, remainingCount)
            );

            // 실제 API 수신 데이터 개수
            int receivedCount = items.getLength();

            // 응답 데이터 개수 검사
            if (receivedCount != expectedCount) {

                throw new IllegalStateException(
                    "API 응답 건수 불일치"
                    + " / 페이지: " + pageNo
                    + " / 예상: " + expectedCount
                    + " / 실제: " + receivedCount
                );
            }
            //반복문을 통한 데이터 추출
            for (int i = 0; i < items.getLength(); i++) {
            	
                Element item = (Element) items.item(i);

                String statId = getTagValue(item, "statId");
                String statNm = getTagValue(item, "statNm");
                String latText = getTagValue(item, "lat");
                String lngText = getTagValue(item, "lng");
                String zcode = getTagValue(item, "zcode");
                // 충전소 상세정보 추출
                String addr = getTagValue(item, "addr");
                String addrDetail = getTagValue(item, "addrDetail");
                String useTime = getTagValue(item, "useTime");
                String bnm = getTagValue(item, "bnm");
                String busiNm = getTagValue(item, "busiNm");
                String busiCall = getTagValue(item, "busiCall");
                String zscode = getTagValue(item, "zscode");
                String parkingFree = getTagValue(item, "parkingFree");
                // 필수 데이터 누락 및 길이 검사
                if (statId.isEmpty()
                	    || statId.length() > 8
                	    || statNm.isEmpty()
                	    || statNm.length() > 100
                	    || latText.isEmpty()
                	    || lngText.isEmpty()
                	    || !zcode.matches("[0-9]{2}")) {

                	    // 추가: 제외되는 충전소 정보 확인
                	    System.out.println("===== 충전소 데이터 제외 =====");
                	    System.out.println("충전소 ID: " + statId);
                	    System.out.println("충전소명: " + statNm);
                	    System.out.println("위도: " + latText);
                	    System.out.println("경도: " + lngText);
                	    System.out.println("지역코드: " + zcode);

                	    continue;
                }

                double lat;
                double lng;

                // 좌표 숫자 변환
                try {
                    lat = Double.parseDouble(latText);
                    lng = Double.parseDouble(lngText);

                } catch (NumberFormatException e) {

                    System.out.println("좌표 변환 실패: " + statId);
                    System.out.println("위도: " + latText);
                    System.out.println("경도: " + lngText);

                    continue;
                }

                // 좌표 유효성 검사
                if (!Double.isFinite(lat)
                	    || !Double.isFinite(lng)
                	    || Math.abs(lat) > 90
                	    || Math.abs(lng) > 180) {

                	    System.out.println("잘못된 좌표: " + statId);
                	    System.out.println("위도: " + lat);
                	    System.out.println("경도: " + lng);

                	    continue;
                }

                // Station 객체 생성
                Station station = new Station(
                    statId, statNm, lat, lng, zcode
                );
                station.setAddr(addr);
                station.setAddrDetail(addrDetail);
                station.setUseTime(useTime);
                station.setBnm(bnm);
                station.setBusiNm(busiNm);
                station.setBusiCall(busiCall);
                station.setZscode(zscode);
                station.setParkingFree(parkingFree);
                // 목록에 객체 추가
                list.add(station);
            }

            //결과 확인
            System.out.println(
                "API 수신 건수: " + items.getLength()
            );

            System.out.println(
                "객체 변환 건수: " + list.size()
            );

            System.out.println(
                "제외된 건수: " +
                (items.getLength() - list.size())
            );
            //return new StationPage(totalCount, list);를 try문 내부에 작성?
            return new StationPage(totalCount, list);

        } catch (Exception e) {

            throw new IllegalStateException(
                "충전소 XML 처리 실패", e
            );
        }
    }

    // XML 태그 내부 문자열 추출
    private String getTagValue(
            Element item, String tagName) {

        NodeList nodes =
                item.getElementsByTagName(tagName);

        if (nodes.getLength() == 0) {
            return "";
        }

        return nodes.item(0).getTextContent().trim();
    }
    // API에서 가져온 충전소를 DB에 저장
    public int importStations() {
    	ArrayList<Station> list = parseStations();

        return stationSaveService.saveStations(list);
    }
    // 전체 API 페이지 수 계산
    public int calculateTotalPages(
            int totalCount, int numOfRows) {

        if (totalCount < 0 || numOfRows <= 0) {
            throw new IllegalArgumentException(
                "잘못된 데이터 개수 또는 페이지 크기"
            );
        }

        int totalPages = (int) Math.ceil(
            (double) totalCount / numOfRows
        );

        return totalPages;
    }
 // 여러 페이지의 충전소 데이터 수집
    public ArrayList<Station> fetchStationPages(
            int numOfRows, int maxPages) {

        // 매개변수 검사
        if (numOfRows <= 0 || maxPages <= 0) {
            throw new IllegalArgumentException(
                "잘못된 페이지 요청 값"
            );
        }

        // 전체 수집 데이터를 저장할 목록
        ArrayList<Station> allStations = new ArrayList<>();

        // 첫 번째 페이지 호출
        StationPage firstPage =
        	    parseStationPageWithRetry(1, numOfRows);

        // 전체 페이지 수 계산
        int totalCount = firstPage.totalCount();

        int totalPages =
            calculateTotalPages(totalCount, numOfRows);

        // 이번에 호출할 마지막 페이지
        int endPage = Math.min(totalPages, maxPages);

        System.out.println("전체 페이지: " + totalPages);
        System.out.println("이번 수집 범위: " + endPage);

        if (totalPages == 0) {
            return allStations;
        }

        // 첫 번째 페이지 재사용
        allStations.addAll(firstPage.stations());

        // 두 번째 페이지부터 반복 호출
        for (int pageNo = 2; pageNo <= endPage; pageNo++) {

            // 다음 API 요청 전 1초 대기
            waitBeforeNextRequest();

            StationPage page =
            	    parseStationPageWithRetry(pageNo, numOfRows);

            allStations.addAll(page.stations());

            System.out.println(
                "수집 진행: " + pageNo + "/" + endPage
            );
        }

        System.out.println(
            "최종 수집 객체 수: " + allStations.size()
        );

        return allStations;
    }
 // 여러 페이지의 충전소 데이터를 페이지별로 DB에 저장
    public int importStationPages(
            int numOfRows, int maxPages) {

        return importStationPages(
            numOfRows, 1, maxPages
        );
    }
 // 지정한 페이지부터 API 수집 및 DB 저장
    public int importStationPages(
            int numOfRows, int startPage, int maxPages) {

        // 1. 매개변수 유효성 검사
        if (numOfRows <= 0
            || startPage <= 0
            || maxPages <= 0) {

            throw new IllegalArgumentException(
                "잘못된 페이지 요청 값"
            );
        }

        // 2. 시작 페이지 호출
        System.out.println(
            "API 요청 시작: " + startPage + "페이지"
        );

        StationPage firstPage =
            parseStationPageWithRetry(startPage, numOfRows);

        // 3. 전체 페이지 수 계산
        int totalCount = firstPage.totalCount();

        int totalPages =
            calculateTotalPages(totalCount, numOfRows);

        if (totalPages == 0 && startPage == 1) {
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

        int totalResult = 0;

        System.out.println("전체 페이지: " + totalPages);
        System.out.println("시작 페이지: " + startPage);
        System.out.println("종료 페이지: " + endPage);

        // 6. 시작 페이지 저장
        totalResult += stationSaveService.saveStations(
            firstPage.stations()
        );

        System.out.println(
            "저장 완료 페이지: " + startPage
        );

        // 7. 다음 페이지부터 반복 호출 및 저장
        for (int pageNo = startPage + 1;
                 pageNo <= endPage;
                 pageNo++) {

            waitBeforeNextRequest();

            System.out.println(
                "API 요청 시작: " + pageNo + "페이지"
            );

            StationPage page =
                parseStationPageWithRetry(pageNo, numOfRows);

            int result =
                stationSaveService.saveStations(
                    page.stations()
                );

            totalResult += result;

            System.out.println(
                "저장 완료 페이지: " + pageNo
            );

            System.out.println(
            	    "누적 MERGE 성공 처리 건수: " + totalResult
            );
        }

        // 8. 최종 결과 반환
        System.out.println("수집 및 저장 작업 완료");

        return totalResult;
    }
 // API 요청 간격 조절
    private void waitBeforeNextRequest() {

        try {
            Thread.sleep(1000);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                "API 수집 작업이 중단되었습니다.", e
            );
        }
    }
 // API 호출 실패 시 제한적으로 재시도
    private StationPage parseStationPageWithRetry(
            int pageNo, int numOfRows) {

        int maxRetries = 2;
        int retryCount = 0;

        while (true) {

            try {

                return parseStationPage(pageNo, numOfRows);

            } catch (HttpServerErrorException
                    | ResourceAccessException e) {

                // 재시도할 서버 오류인지 확인
                if (e instanceof HttpServerErrorException serverError) {

                    int status = serverError.getStatusCode().value();

                    if (status != 500 && status != 502
                        && status != 503 && status != 504) {

                        throw e;
                    }
                }

                // 최대 재시도 횟수 초과 여부 확인
                if (retryCount >= maxRetries) {

                    System.out.println(
                        "API 수집 최종 실패: " + pageNo + "페이지"
                    );

                    throw e;
                }

                retryCount++;

                System.out.println(
                    "API 호출 실패: " + pageNo + "페이지"
                );

                System.out.println(
                    "재시도 진행: " + retryCount + "/" + maxRetries
                );

                waitBeforeRetry(retryCount);
            }
        }
    }
 // 재시도 횟수에 따른 대기 시간 조절
    private void waitBeforeRetry(int retryCount) {

        long delay = 2000L * retryCount;

        try {

            Thread.sleep(delay);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                "API 재시도 작업이 중단되었습니다.", e
            );
        }
    }
    
    
}

