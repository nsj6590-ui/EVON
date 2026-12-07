package kh.evion.charge.station;

import java.io.StringReader;
import java.util.ArrayList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.springframework.stereotype.Service;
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
    public StationPage parseStationPage(
            int pageNo, int numOfRows) {

        String xmlData =
            stationAPIService.getChargerInfo(pageNo, numOfRows);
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

            //반복문을 통한 데이터 추출
            for (int i = 0; i < items.getLength(); i++) {

                Element item = (Element) items.item(i);

                String statId = getTagValue(item, "statId");
                String statNm = getTagValue(item, "statNm");
                String latText = getTagValue(item, "lat");
                String lngText = getTagValue(item, "lng");
                String zcode = getTagValue(item, "zcode");

                // 필수 데이터 누락 및 길이 검사
                if (statId.isEmpty()
                    || statId.length() > 8
                    || statNm.isEmpty()
                    || statNm.length() > 100
                    || latText.isEmpty()
                    || lngText.isEmpty()
                    || !zcode.matches("[0-9]{2}")) {

                    continue;
                }

                double lat;
                double lng;

                // 좌표 숫자 변환
                try {
                    lat = Double.parseDouble(latText);
                    lng = Double.parseDouble(lngText);

                } catch (NumberFormatException e) {
                    continue;
                }

                // 좌표 유효성 검사
                if (!Double.isFinite(lat)
                    || !Double.isFinite(lng)
                    || Math.abs(lat) > 90
                    || Math.abs(lng) > 180) {

                    continue;
                }

                // Station 객체 생성
                Station station = new Station(
                    statId, statNm, lat, lng, zcode
                );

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
            parseStationPage(1, numOfRows);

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

            StationPage page =
                parseStationPage(pageNo, numOfRows);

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
}

