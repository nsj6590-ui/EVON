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

    // 페이지별 API 호출
    public String getChargerInfo(int pageNo, int numOfRows) {
    	//페이지 번호 검사
    	 if (pageNo <= 0) {
    	        throw new IllegalArgumentException(
    	            "페이지 번호는 1 이상이어야 합니다."
    	        );
    	    }

    	    if (numOfRows < 10 || numOfRows > 9999) {
    	        throw new IllegalArgumentException(
    	            "요청 건수는 10~9999 사이여야 합니다."
    	        );
    	    }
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