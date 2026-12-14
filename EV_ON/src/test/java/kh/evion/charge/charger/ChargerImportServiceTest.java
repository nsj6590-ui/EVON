package kh.evion.charge.charger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import kh.evion.charge.station.StationAPIService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import kh.evion.charge.station.StationImportService;
import java.util.LinkedHashSet;
import java.util.Set;
@SpringBootTest
class ChargerImportServiceTest {

    @Autowired
    private StationAPIService stationAPIService;

    @Autowired
    private ChargerImportService chargerImportService;
    
    @Autowired
    private ChargerSaveService chargerSaveService;

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private StationImportService stationImportService;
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
    @Test
    @Tag("db-import")
    void saveChargersToDatabase() {
    	
        // 1. 기존 API에서 XML 받기
        String xmlData = stationAPIService.getChargerInfo();

        // 2. 기존 파싱 메서드 사용
        List<Charger> chargers =
                chargerImportService.parseChargers(xmlData);

        // 3. 충전소ID + 충전기ID로 중복 제거
        Map<String, Charger> chargerMap = new LinkedHashMap<>();

        for (Charger charger : chargers) {

            String key = charger.getStatId()
                    + ":" + charger.getChgerId();

            chargerMap.putIfAbsent(key, charger);

            if (chargerMap.size() >= 10) {
                break;
            }
        }

        List<Charger> saveList =
                new ArrayList<>(chargerMap.values());

        if (saveList.isEmpty()) {
            throw new IllegalStateException(
                    "저장할 충전기가 없습니다.");
        }

        // 4. 기존 STAT에 부모 충전소가 있는지 확인
        for (Charger charger : saveList) {

            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM STAT WHERE STAT_ID = ?",
                    Integer.class,
                    charger.getStatId()
            );

            if (count == null || count == 0) {
                throw new IllegalStateException(
                        "STAT에 없는 충전소: " + charger.getStatId());
            }
        }

        // 5. 실제 Oracle DB 저장
        int result = chargerSaveService.saveChargers(saveList);

        System.out.println("===== 충전기 DB 저장 완료 =====");
        System.out.println("파싱 건수: " + chargers.size());
        System.out.println("저장 대상: " + saveList.size());
        System.out.println("MERGE 처리 행 수: " + result);
    }
    @Test
    @Tag("db-import")
    void importTwoPages() {

        int result = chargerImportService.importChargerPages(
            50,  // 페이지당 50건
            1,   // 1페이지부터 시작
            2    // 총 2페이지 처리
        );

        System.out.println("총 MERGE 처리 행 수: " + result);
    }
    @Test
    @Tag("db-import")
    void resumeChargerImport() {

        int pageSize = 50;
        int startPage = 3;
        int maxPages = 2;

        int result = chargerImportService.importChargerPages(
                pageSize,
                startPage,
                maxPages
        );

        System.out.println("이어받기 MERGE 처리 행 수: " + result);
    }
    @Test
    @Tag("db-import")
    void importAllChargers() {

        // 전국 충전기 수집 설정
    	int pageSize = 800;
    	int startPage = 13;
    	int maxPages = Integer.MAX_VALUE;

        System.out.println("===== 전국 충전기 수집 시작 =====");

        int result = chargerImportService.importChargerPages(
                pageSize,
                startPage,
                maxPages
        );

        System.out.println("===== 전국 충전기 수집 완료 =====");
        System.out.println("총 MERGE 처리 행 수: " + result);
    }

@Test
void findMissingStationsOnPage12() {

    int pageSize = 800;
    int pageNo = 12;

    // 1. 오류가 발생한 12페이지 API 요청
    String xmlData =
            stationAPIService.getChargerInfo(pageNo, pageSize);

    // 2. 충전기 데이터 파싱
    List<Charger> chargers =
            chargerImportService.parseChargers(xmlData);

    // 3. 중복 충전소 ID 제거
    Set<String> stationIds = new LinkedHashSet<>();

    for (Charger charger : chargers) {
        stationIds.add(charger.getStatId());
    }

    // 4. STAT 테이블에 존재하는지 검사
    int missingCount = 0;

    for (String statId : stationIds) {

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM STAT WHERE STAT_ID = ?",
                Integer.class,
                statId
        );

        if (count == null || count == 0) {

            missingCount++;

            // 콘솔 출력은 처음 20개까지만
            if (missingCount <= 20) {
                System.out.println(
                        "STAT에 없는 충전소 ID: " + statId
                );
            }
        }
    }

    System.out.println("=======================");
    System.out.println("검사 페이지: " + pageNo);
    System.out.println("충전기 수: " + chargers.size());
    System.out.println("고유 충전소 수: " + stationIds.size());
    System.out.println("부모 없는 충전소 수: " + missingCount);
	}
	@Test
	@Tag("db-import")
	void repairStationsOnPage12() {
	
	    int result = stationImportService.importStationPages(
	        800,
	        554,
	        Integer.MAX_VALUE
	    );
	    System.out.println("전국 충전소 상세정보 갱신 완료");
	    System.out.println("충전소 MERGE 처리 건수: " + result);
	}
}