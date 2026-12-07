package kh.evion.charge.station;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

public class StationRetryTest {

    // 1. 테스트용 API 내부 클래스
    class TestStationAPIService extends StationAPIService {

        // API 호출 횟수
        private int callCount = 0;

        private int failuresBeforeSuccess = 1;

        private RuntimeException failure =
        		new ResourceAccessException("테스트용 통신 오류");
        // 가상의 정상 XML 응답
        private String xml = """
            <response>
                <header>
                    <resultCode>00</resultCode>
                    <totalCount>1</totalCount>
                </header>
                <body>
                    <items>
                        <item>
                            <statId>ME174013</statId>
                            <statNm>테스트충전소</statNm>
                            <lat>37.476296</lat>
                            <lng>126.9583876</lng>
                            <zcode>11</zcode>
                        </item>
                    </items>
                </body>
            </response>
            """;

        // 기존 API 호출 메서드 재정의
        @Override
        public String getChargerInfo(
                int pageNo, int numOfRows) {

            callCount++;

            System.out.println(
                "API 호출 횟수: " + callCount
            );

            // 최초 호출 시 강제로 오류 발생
            if (callCount <= failuresBeforeSuccess) {

                throw failure;
            }

            // 두 번째 호출부터 정상 XML 반환
            return xml;
        }
    }

    // 2. Retry 기능 테스트
    @Test
    void retrySuccessTest() {

        // 테스트용 API 객체 생성
        TestStationAPIService api =
            new TestStationAPIService();

        // 데이터 수집 서비스에 테스트 객체 전달
        StationImportService service =
            new StationImportService(api, null);

        // 데이터 수집 실행
        int result =
            service.fetchStationPages(700, 1).size();

        // 수집된 객체 개수 검증
        assertEquals(1, result);

        // API 호출 횟수 검증
        assertEquals(2, api.callCount);

        System.out.println("Retry 테스트 성공");
    }
    @Test
    void retryFailureTest() {

        TestStationAPIService api =
            new TestStationAPIService();

        // 최초 요청과 재시도 모두 실패하도록 설정
        api.failuresBeforeSuccess = 3;

        StationImportService service =
            new StationImportService(api, null);

        assertThrows(
            ResourceAccessException.class,
            () -> service.fetchStationPages(700, 1)
        );

        assertEquals(3, api.callCount);

        System.out.println("최대 재시도 횟수 검증 성공");
    }
}