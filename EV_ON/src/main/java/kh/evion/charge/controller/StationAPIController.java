package kh.evion.charge.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import kh.evion.charge.station.StationAPIService;

@RestController
public class StationAPIController {

    private final StationAPIService stationAPIService;

    public StationAPIController(StationAPIService stationAPIService) {
        this.stationAPIService = stationAPIService;
    }

    @GetMapping(
    	    value = "/charge/stations",
    	    produces = MediaType.APPLICATION_XML_VALUE
    	)
    	public String getStations() {
    	    return stationAPIService.getChargerInfo();
    	}
}