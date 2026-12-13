package kh.evion.charge.charger;

import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.executor.BatchResult;
import org.apache.ibatis.session.ExecutorType;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionTemplate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;

import kh.evion.charge.model.vo.Station;
import kh.evion.charge.station.StationSaveService;
@Service
public class ChargerSaveService {

    private final SqlSessionTemplate batchSqlSession;
 // 충전소 저장 서비스 연결
    private final StationSaveService stationSaveService;
    
    // 1. Batch 실행 방식 설정
    public ChargerSaveService(
            SqlSessionFactory sqlSessionFactory,
            StationSaveService stationSaveService) {

        this.batchSqlSession = new SqlSessionTemplate(
            sqlSessionFactory,
            ExecutorType.BATCH
        );

        this.stationSaveService = stationSaveService;
    }

    @Transactional
    public int saveChargers(List<Charger> chargers) {

        // 2. 저장 소요 시간 측정 시작
        long startTime = System.nanoTime();

        // 3. 중복 제거용 Map 생성
        Map<String, Charger> chargerMap =
                new LinkedHashMap<>();

        // 4. 충전소ID + 충전기ID 기준 중복 제거
        for (Charger charger : chargers) {

            String key = charger.getStatId()
                    + ":" + charger.getChgerId();

            chargerMap.putIfAbsent(key, charger);
        }

        // 5. Batch 실행용 Mapper 가져오기
        ChargerMapper batchMapper =
                batchSqlSession.getMapper(
                    ChargerMapper.class
                );

        // 6. MERGE 실행 요청 누적
        for (Charger charger : chargerMap.values()) {

            batchMapper.mergeCharger(charger);
        }

        // 7. 누적된 SQL 일괄 실행
        List<BatchResult> batchResults =
                batchSqlSession.flushStatements();

        // 8. 실행 결과 확인
        int result = 0;
        int unknownCount = 0;

        for (BatchResult batchResult : batchResults) {

            for (int count : batchResult.getUpdateCounts()) {

                if (count == 1) {

                    result++;

                } else if (count == Statement.SUCCESS_NO_INFO) {

                    result++;
                    unknownCount++;

                } else {

                    throw new IllegalStateException(
                        "예상하지 못한 MERGE 실행 결과: " + count
                    );
                }
            }
        }

        // 9. 실행 결과 개수 검사
        if (result != chargerMap.size()) {

            throw new IllegalStateException(
                "Batch 처리 대상과 실행 결과 개수가 다릅니다."
            );
        }

        // 10. 저장 소요 시간 계산
        long elapsedTime =
                (System.nanoTime() - startTime) / 1_000_000;

        // 11. 저장 결과 출력
        System.out.println(
            "파싱 데이터: " + chargers.size()
        );

        System.out.println(
            "중복 제외 건수: "
            + (chargers.size() - chargerMap.size())
        );

        System.out.println(
            "저장 대상 충전기: " + chargerMap.size()
        );

        System.out.println(
            "Batch 성공 처리 건수: " + result
        );

        System.out.println(
            "정확한 행 수 미제공 건수: " + unknownCount
        );

        System.out.println(
            "Batch 처리 시간: " + elapsedTime + "ms"
        );

        return result;
    }
    @Transactional
    public int saveStationAndChargers(
            ArrayList<Station> stations,
            List<Charger> chargers) {

        // 1. 부모 충전소 먼저 저장
        int stationResult =
                stationSaveService.saveStations(stations);

        // 2. 자식 충전기 저장
        int chargerResult =
                saveChargers(chargers);

        // 3. 저장 결과 출력
        System.out.println(
            "충전소 Batch 처리 건수: " + stationResult
        );

        System.out.println(
            "충전기 Batch 처리 건수: " + chargerResult
        );

        // 4. 충전기 처리 건수 반환
        return chargerResult;
    }
}