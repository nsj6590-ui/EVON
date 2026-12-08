package kh.evion;

import java.util.ArrayList;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import kh.evion.charge.model.vo.Station;
import kh.evion.charge.model.vo.StationPage;
import kh.evion.charge.station.StationImportService;

@SpringBootTest
class StationImportTest {

    @Autowired
    private StationImportService stationImportService;

    @Test
    void importTest() {

        int result = stationImportService.importStations();

        System.out.println("최종 처리 결과: " + result);

    }
    @Test
    void pageTest() {

        int numOfRows = 800;

        StationPage page =
            stationImportService.parseStationPage(1, numOfRows);

        int totalCount = page.totalCount();

        int totalPages =
            stationImportService.calculateTotalPages(
                totalCount, numOfRows
            );

        System.out.println("전체 데이터 개수: " + totalCount);

        System.out.println(
            "현재 페이지 객체 개수: " + page.stations().size()
        );

        System.out.println("페이지당 요청 개수: " + numOfRows);

        System.out.println("전체 페이지 수: " + totalPages);
    }
    @Test
    void multiplePageTest() {

        int numOfRows = 800;
        int maxPages = 3;

        ArrayList<Station> list =
            stationImportService.fetchStationPages(
                numOfRows, maxPages
            );

        System.out.println(
            "최종 수집 결과: " + list.size()
        );
    }
    @Test
    void multiplePageImportTest() {

        int numOfRows = 700;
        int startPage = 1;
        int maxPages = 10;

        long startTime = System.nanoTime();

        int result =
            stationImportService.importStationPages(
                numOfRows, startPage, maxPages
            );

        long elapsedTime =
            (System.nanoTime() - startTime) / 1_000_000;

        System.out.println(
            "최종 MERGE 성공 처리 건수: " + result
        );

        System.out.println(
            "전체 수집 및 저장 시간: " + elapsedTime + "ms"
        );
    }
    @Test
    void nationalStationImportTest() {

        int numOfRows = 800;

        // 50페이지까지 저장 완료했으므로 51페이지부터 시작
        int startPage = 51;

        // 실제 전체 페이지 수를 넘지 않도록
        // Service의 Math.min()에서 제한함
        int maxPages = Integer.MAX_VALUE;

        long startTime = System.nanoTime();

        int result =
            stationImportService.importStationPages(
                numOfRows,
                startPage,
                maxPages
            );

        long elapsedTime =
            (System.nanoTime() - startTime) / 1_000_000;

        System.out.println("재시작 페이지: " + startPage);
        System.out.println("최종 MERGE 처리 건수: " + result);
        System.out.println("전체 수집 및 저장 시간: " + elapsedTime + "ms");
    }
    
}