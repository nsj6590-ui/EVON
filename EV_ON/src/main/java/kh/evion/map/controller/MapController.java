package kh.evion.map.controller;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;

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
	
	private Set<String> getCompatibleTypes(boolean compatibleOnly, HttpSession session) {
	    if(!compatibleOnly) {
	        return Set.of();
	    }
	    Member loginUser = (Member)session.getAttribute("loginUser");
	    if(loginUser == null) {
	        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
	    }
	    Set<String> compatibleTypes = ConnectorUtil.getCompatibleTypes(loginUser.getConnectorType());
	    if(compatibleTypes.isEmpty()) {
	        throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
	    }
	    return compatibleTypes;
	}
	
	@ResponseBody
	@GetMapping("/stations")
	public List<Station> selectStationsInArea(
	        @RequestParam("south") double south,
	        @RequestParam("north") double north,
	        @RequestParam("west") double west,
	        @RequestParam("east") double east,
	        @RequestParam("zoom") int zoom,
	        @RequestParam(value = "compatibleOnly", defaultValue = "false") boolean compatibleOnly,
	        HttpSession session) {
	    Set<String> compatibleTypes = getCompatibleTypes(compatibleOnly, session);
	    return mService.selectStationsInArea(south, north, west, east, zoom, compatibleTypes);
	}
	
	@ResponseBody
	@GetMapping("/regions")
	public List<Map<String, Object>> selectRegionCounts(
	        @RequestParam(value = "compatibleOnly", defaultValue = "false") boolean compatibleOnly,
	        HttpSession session) {
	    Set<String> compatibleTypes = getCompatibleTypes(compatibleOnly, session);
	    return mService.selectRegionCounts(compatibleTypes);
	}
	
	@ResponseBody
	@GetMapping("/searchStation")
	public ResponseEntity<List<Station>> searchStation(
	        @RequestParam("keyword") String keyword,
	        @RequestParam(value = "after", required = false) String after,
	        @RequestParam(value = "compatibleOnly", defaultValue = "false") boolean compatibleOnly,
	        HttpSession session) {
	    if(keyword.isBlank()) return ResponseEntity.ok(List.of());
	    Set<String> compatibleTypes = getCompatibleTypes(compatibleOnly, session);
	    List<Station> rows = mService.searchStation(keyword.trim(), after, SEARCH_PAGE_SIZE + 1, compatibleTypes);
	    if(rows.size() <= SEARCH_PAGE_SIZE) return ResponseEntity.ok(rows);
	    List<Station> page = rows.subList(0, SEARCH_PAGE_SIZE);
	    return ResponseEntity.ok()
	            .header("X-Next-Station-Id", page.getLast().getStatId())
	            .body(page);
	}
}