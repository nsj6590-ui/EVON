package kh.evion.charge.station;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class StationAPIServiceTest {

    @Autowired
    private StationAPIService stationAPIService;

    @Test
    void getChargerInfoTest() {

        String result = stationAPIService.getChargerInfo();

        assertNotNull(result);
        assertFalse(result.isBlank());

        System.out.println("===== 충전소 API 응답 =====");
        System.out.println(result);
    }
}