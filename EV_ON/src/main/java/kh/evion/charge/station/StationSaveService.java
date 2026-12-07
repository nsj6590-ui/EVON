package kh.evion.charge.station;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import kh.evion.charge.model.mapper.StationMapper;
import kh.evion.charge.model.vo.Station;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StationSaveService {

    private final StationMapper stationMapper;

    @Transactional
    public int saveStations(ArrayList<Station> list) {

        // 1. 중복 제거용 Map 생성
        Map<String, Station> stationMap =
                new LinkedHashMap<>();

        // 2. statId 기준 중복 제거
        for (Station station : list) {

            stationMap.putIfAbsent(
                station.getStatId(),
                station
            );
        }

        // 3. DB 처리 결과 저장
        int result = 0;

        // 4. 중복 제거된 충전소 저장
        for (Station station : stationMap.values()) {

            result += stationMapper.mergeStation(station);
        }

        // 5. 저장 결과 확인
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
}