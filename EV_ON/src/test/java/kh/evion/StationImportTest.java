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

        int numOfRows = 50;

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

        int numOfRows = 50;
        int maxPages = 3;

        ArrayList<Station> list =
            stationImportService.fetchStationPages(
                numOfRows, maxPages
            );

        System.out.println(
            "최종 수집 결과: " + list.size()
        );
    }
}