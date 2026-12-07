package kh.evion.charge.station;

import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.ibatis.executor.BatchResult;
import org.apache.ibatis.session.ExecutorType;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionTemplate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kh.evion.charge.model.mapper.StationMapper;
import kh.evion.charge.model.vo.Station;

@Service
public class StationSaveService {

    private final SqlSessionTemplate batchSqlSession;

    // Batch 실행 방식 설정
    public StationSaveService(
            SqlSessionFactory sqlSessionFactory) {

        this.batchSqlSession = new SqlSessionTemplate(
            sqlSessionFactory,
            ExecutorType.BATCH
        );
    }

    @Transactional
    public int saveStations(ArrayList<Station> list) {

        // 1. 저장 소요 시간 측정 시작
        long startTime = System.nanoTime();

        // 2. 중복 제거용 Map 생성
        Map<String, Station> stationMap =
            new LinkedHashMap<>();

        // 3. statId 기준 중복 제거
        for (Station station : list) {

            stationMap.putIfAbsent(
                station.getStatId(),
                station
            );
        }

        // 4. Batch 실행용 Mapper 가져오기
        StationMapper batchMapper =
            batchSqlSession.getMapper(
                StationMapper.class
            );

        // 5. MERGE 실행 요청 누적
        for (Station station : stationMap.values()) {

            batchMapper.mergeStation(station);
        }

        // 6. 누적된 SQL 일괄 실행
        List<BatchResult> batchResults =
            batchSqlSession.flushStatements();

        // 7. 실행 결과 확인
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

        // 실행 결과 개수 검사
        if (result != stationMap.size()) {

            throw new IllegalStateException(
                "Batch 처리 대상과 실행 결과 개수가 다릅니다."
            );
        }

        // 8. 저장 소요 시간 계산
        long elapsedTime =
            (System.nanoTime() - startTime) / 1_000_000;

        // 9. 저장 결과 출력
        System.out.println(
            "파싱 데이터: " + list.size()
        );

        System.out.println(
            "중복 제외 건수: " +
            (list.size() - stationMap.size())
        );

        System.out.println(
            "저장 대상 충전소: " + stationMap.size()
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
}