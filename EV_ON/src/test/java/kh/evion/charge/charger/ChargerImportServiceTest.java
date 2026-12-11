package kh.evion.charge.charger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import kh.evion.charge.station.StationAPIService;

@SpringBootTest
class ChargerImportServiceTest {

    @Autowired
    private StationAPIService stationAPIService;

    @Autowired
    private ChargerImportService chargerImportService;

    @Test
    void testParseChargers() {

        // 1. 기존 API에서 XML 데이터 가져오기
        String xmlData = stationAPIService.getChargerInfo();

        assertNotNull(xmlData, "API 응답이 null입니다.");

        // 2. XML을 Charger 객체 목록으로 변환
        List<Charger> chargers =
                chargerImportService.parseChargers(xmlData);

        // 3. 변환된 데이터가 있는지 확인
        assertFalse(chargers.isEmpty(), "변환된 충전기가 없습니다.");

        // 4. 변환 결과 최대 10개 출력
        chargers.stream()
                .limit(10)
                .forEach(charger -> {

                    System.out.println("-------------------");
                    System.out.println("충전소 ID : "
                            + charger.getStatId());
                    System.out.println("충전기 ID : "
                            + charger.getChgerId());
                    System.out.println("충전기 타입 : "
                            + charger.getChgerType());
                    System.out.println("충전용량 : "
                            + charger.getOutputKw());
                });

        System.out.println("총 변환 건수 : "
                + chargers.size());
    }
}