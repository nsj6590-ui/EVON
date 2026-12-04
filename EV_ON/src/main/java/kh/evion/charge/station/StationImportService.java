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
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StationImportService {
	private final StationAPIService stationAPIService;
	// API 데이터 수신 및 XML 파싱
    public ArrayList<Station> parseStations() {

        String xmlData = stationAPIService.getChargerInfo();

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

            // 2. XML 문자열 파싱
            Document xmlDoc = builder.parse(
                new InputSource(new StringReader(xmlData))
            );

            // 3. API 정상 응답 여부 확인
            String resultCode = getTagValue(
                xmlDoc.getDocumentElement(), "resultCode"
            );

            if (!"00".equals(resultCode)) {
                throw new IllegalStateException(
                    "API 응답 오류: " + resultCode
                );
            }

            // 4. 모든 item 요소 선택
            NodeList items =
                    xmlDoc.getElementsByTagName("item");

            // 5. 반복문을 통한 데이터 추출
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

                // 6. Station 객체 생성
                Station station = new Station(
                    statId, statNm, lat, lng, zcode
                );

                // 7. 목록에 객체 추가
                list.add(station);
            }

            // 8. 결과 확인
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

        } catch (Exception e) {

            throw new IllegalStateException(
                "충전소 XML 처리 실패", e
            );
        }

        return list;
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
}

