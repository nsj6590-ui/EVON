package kh.evion.map.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.http.HttpSession;
import kh.evion.charge.model.vo.Station;
import kh.evion.common.util.ConnectorUtil;
import kh.evion.map.model.service.MapService;
import kh.evion.map.model.vo.Maps;
import kh.evion.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/map")
public class MapController {
	private static final int SEARCH_PAGE_SIZE = 20;
	private final MapService mService;
	@GetMapping("/mapview")
	public String mapView(HttpSession session, Model model) {
		Member loginUser = (Member)session.getAttribute("loginUser");
	    String connectorType = loginUser != null ? loginUser.getConnectorType() : null;
	    model.addAttribute("loggedIn", loginUser != null);
	    model.addAttribute("memberConnectorType", connectorType);
	    model.addAttribute("compatibleTypes", ConnectorUtil.getCompatibleTypes(connectorType));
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
	public ResponseEntity<List<Station>> searchStation(
			@RequestParam("keyword") String keyword,
			@RequestParam(value = "after", required = false) String after) {
		if (keyword.isBlank()) return ResponseEntity.ok(List.of());
		List<Station> rows = mService.searchStation(keyword.trim(), after, SEARCH_PAGE_SIZE + 1);
		if (rows.size() <= SEARCH_PAGE_SIZE) return ResponseEntity.ok(rows);

		// 한 건을 더 읽어 다음 페이지가 있을 때만 마지막 표시 ID를 전달
		List<Station> page = rows.subList(0, SEARCH_PAGE_SIZE);
		return ResponseEntity.ok()
				.header("X-Next-Station-Id", page.getLast().getStatId())
				.body(page);
	}
}