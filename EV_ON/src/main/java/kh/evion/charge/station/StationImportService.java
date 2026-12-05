package kh.evion.charge.station;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import kh.evion.charge.model.mapper.StationMapper;
import kh.evion.charge.model.vo.Station;
import kh.evion.charge.model.vo.StationPage;
import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class StationImportService {
	private final StationAPIService stationAPIService;
	private final StationMapper stationMapper;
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
    @Transactional
    public int importStations() {

        // 1. API 데이터 수신 및 파싱
        ArrayList<Station> list = parseStations();

        // 2. 중복 제거에 사용할 Map 생성
        Map<String, Station> stationMap =
                new LinkedHashMap<>();

        // 3. statId 기준 중복 제거
        for (Station station : list) {

            stationMap.putIfAbsent(
                station.getStatId(),
                station
            );
        }

        // 4. DB 처리 결과를 저장할 변수
        int result = 0;

        // 5. 중복 제거된 충전소 DB 저장
        for (Station station : stationMap.values()) {

            result += stationMapper.mergeStation(station);
        }

        // 6. 저장 결과 확인
        System.out.println("파싱 데이터: " + list.size());

        System.out.println(
            "중복 제외 건수: " +
            (list.size() - stationMap.size())
        );

        System.out.println(
            "저장 대상 충전소: " + stationMap.size()
        );

        System.out.println("MERGE 처리 행 수: " + result);

        return result;
        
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
}

