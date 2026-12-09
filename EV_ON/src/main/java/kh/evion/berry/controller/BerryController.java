
package kh.evion.berry.controller;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;

import kh.evion.berry.model.BerryData;




@Controller
public class BerryController {

    private BerryData latestData;
    private Instant receivedAt;

    @GetMapping("/berry")
    public String berry() {
        return "views/berry/berry";
    }

    
    
    
    // 데이터 수신
    @PostMapping("/berry/data")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public synchronized void receive(@RequestBody BerryData data) {
        if (data == null || !data.valid()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid data");
        }

        latestData = data;
        receivedAt = Instant.now();
    }
    
    
    
    
    

    // 데이터 조회
    @GetMapping("/berry/data")
    @ResponseBody
    public synchronized Map<String, Object> getData() {
        if (latestData == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No data");
        }

        Map<String, Object> result = new HashMap<>();

        result.put("online", latestData.online);
        result.put("visitors", latestData.visitors);
        result.put("views", latestData.views);
        result.put("hourly", latestData.hourly);
        result.put("pageViews", latestData.pageViews);
        result.put("receivedAt", receivedAt.toString());

        boolean connected = Instant.now().isBefore(receivedAt.plusSeconds(15));
        result.put("connected", connected);

        return result;
        
        
        
    }
}






