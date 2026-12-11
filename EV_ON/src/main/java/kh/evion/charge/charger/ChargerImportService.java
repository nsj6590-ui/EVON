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

@Service
public class ChargerImportService {

    // API XML 문자열을 Charger 목록으로 변환
    public List<Charger> parseChargers(String xmlData) {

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

            // XML에서 item 목록 추출
            NodeList items = document.getElementsByTagName("item");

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

            System.out.println("API 수신 건수: " + items.getLength());
            System.out.println("충전기 변환 건수: " + chargers.size());
            System.out.println("식별자 오류 제외 건수: " + skipped);

            return chargers;

        } catch (Exception e) {
            throw new IllegalStateException(
                "충전기 XML 파싱 실패", e
            );
        }
    }

    // XML 태그의 텍스트 추출
    private String getText(Element element, String tagName) {

        NodeList nodes = element.getElementsByTagName(tagName);

        if (nodes.getLength() == 0) {
            return "";
        }

        String value = nodes.item(0).getTextContent();

        return value == null ? "" : value.trim();
    }

    // 충전용량 문자열 → BigDecimal 변환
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
}