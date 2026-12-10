package kh.evion.map.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import kh.evion.charge.model.vo.Station;
import kh.evion.map.model.service.MapService;
import kh.evion.map.model.vo.Maps;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/map")
public class MapController {
	private final MapService mService;
	@GetMapping("/mapview")
	public String mapView() {
		return "views/map/mapview";
	}
	// 지도 범위 내 충전소 조회 (DB만 사용)
	@ResponseBody
	@GetMapping("/stations")
	public List<Station> selectStationsInArea(
			@RequestParam("south") double south,
			@RequestParam("north") double north,
			@RequestParam("west") double west,
			@RequestParam("east") double east,
			@RequestParam("zoom") int zoom) {
		return mService.selectStationsInArea(south, north, west, east, zoom);
	}
	// 시·도별 충전소 집계 조회
	@ResponseBody
	@GetMapping("/regions")
	public List<Map<String, Object>> selectRegionCounts() {
		return mService.selectRegionCounts();
	}
	// 선택한 충전소 상세 정보 조회
	@ResponseBody
	@GetMapping("/stationDetail")
	public ResponseEntity<Maps> getStationDetail(@RequestParam("statId") String statId) {
		Maps data = mService.getStationDetail(statId);
		return data == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(data);
	}
	// 현재 위치에서 선택한 충전소까지 자동차 경로 조회
	@ResponseBody
	@PostMapping("/route")
	public Map<String, Object> getRoute(
			@RequestParam("statId") String statId,
			@RequestParam("lat") double lat,
			@RequestParam("lng") double lng) {
		return mService.getRoute(statId, lat, lng);
	}
	// 충전소명 검색
	@ResponseBody
	@GetMapping("/searchStation")
	public List<Station> searchStation(@RequestParam("keyword") String keyword) {
		return mService.searchStation(keyword);
	}
}