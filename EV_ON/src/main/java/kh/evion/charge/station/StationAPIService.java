package kh.evion.charge.station;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class StationAPIService {

    @Value("${evon.charger.service-key}")
    private String serviceKey;

    private final RestClient restClient = RestClient.create();

    public String getChargerInfo() {

        String xmlData = restClient.get()
            .uri(uri -> uri
                .scheme("https")
                .host("apis.data.go.kr")
                .path("/B552584/EvCharger/getChargerInfo")
                .queryParam("ServiceKey", "{key}")
                .queryParam("pageNo", 1)
                .queryParam("numOfRows", 50)
                .build(serviceKey))
            .retrieve()
            .body(String.class);
    
    System.out.println(xmlData);    

    return xmlData;
        
        
        
        
        
        
        
        
        
        
        
        
        
        
        
        
    }
}