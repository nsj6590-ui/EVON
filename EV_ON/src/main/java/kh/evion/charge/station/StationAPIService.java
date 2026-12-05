package kh.evion.charge.station;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class StationAPIService {

    @Value("${evon.charger.service-key}")
    private String serviceKey;

    private final RestClient restClient = RestClient.create();

    // 기존 호출 방식 유지
    public String getChargerInfo() {

        return getChargerInfo(1, 50);

    }

    // 페이지 번호와 데이터 개수를 전달받는 메서드
    public String getChargerInfo(int pageNo, int numOfRows) {

        String xmlData = restClient.get()
            .uri(uri -> uri
                .scheme("https")
                .host("apis.data.go.kr")
                .path("/B552584/EvCharger/getChargerInfo")
                .queryParam("ServiceKey", "{key}")
                .queryParam("pageNo", pageNo)
                .queryParam("numOfRows", numOfRows)
                .build(serviceKey.trim()))
            .retrieve()
            .body(String.class);

        return xmlData;
    }
}