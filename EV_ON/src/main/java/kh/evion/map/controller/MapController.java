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
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;
import kh.evion.charge.model.vo.Station;
import kh.evion.common.util.ConnectorUtil;
import kh.evion.map.model.service.MapService;
import kh.evion.map.model.vo.Maps;
import kh.evion.member.model.vo.Member;
import lombok.RequiredArgsConstructor;
// 충전소 지도 요청
@Controller
@RequiredArgsConstructor
@RequestMapping("/map")
public class MapController {
	private final MapService mService;
	// 지도 화면 및 회원 커넥터
	@GetMapping("/mapview")
	public String mapView(@SessionAttribute(name = "loginUser", required = false) Member loginUser, Model model) {
		String type = loginUser == null ? null : loginUser.getConnectorType();
		model.addAttribute("memberConnectorType", ConnectorUtil.isValidConnector(type) ? type : null);
		return "views/map/mapview";
	}
	// 호환 필터 사용 권한 및 등록 규격 확인
	private Set<String> getCompatibleTypes(boolean compatibleOnly, Member loginUser) {
		if (!compatibleOnly) return Set.of();
		if (loginUser == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
		Set<String> types = ConnectorUtil.getCompatibleTypes(loginUser.getConnectorType());
		if (types.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		return types;
	}
	// 지도 범위 내 충전소 조회
	@ResponseBody
	@GetMapping("/stations")
	public List<Map<String, Object>> selectStationsInArea(
			@RequestParam("south") double south,
			@RequestParam("north") double north,
			@RequestParam("west") double west,
			@RequestParam("east") double east,
			@RequestParam("zoom") int zoom,
			@RequestParam(value = "compatibleOnly", defaultValue = "false") boolean compatibleOnly,
			@SessionAttribute(name = "loginUser", required = false) Member loginUser) {
		return mService.selectStationsInArea(south, north, west, east, zoom, getCompatibleTypes(compatibleOnly, loginUser));
	}
	// 지역별 충전소 집계
	@ResponseBody
	@GetMapping("/regions")
	public List<Map<String, Object>> selectRegionCounts(
			@RequestParam(value = "level", defaultValue = "all") String level,
			@RequestParam(value = "compatibleOnly", defaultValue = "false") boolean compatibleOnly,
			@SessionAttribute(name = "loginUser", required = false) Member loginUser) {
		return mService.selectRegionCounts(level, getCompatibleTypes(compatibleOnly, loginUser));
	}
	// 충전소명 검색 및 다음 페이지 헤더
	@GetMapping("/searchStation")
	public ResponseEntity<List<Station>> searchStation(
			@RequestParam("keyword") String keyword,
			@RequestParam(value = "after", required = false) String after,
			@RequestParam(value = "compatibleOnly", defaultValue = "false") boolean compatibleOnly,
			@SessionAttribute(name = "loginUser", required = false) Member loginUser) {
		if (keyword.isBlank()) return ResponseEntity.ok(List.of());
		Maps.SearchPage page = mService.searchStation(keyword.trim(), after, getCompatibleTypes(compatibleOnly, loginUser));
		ResponseEntity.BodyBuilder response = ResponseEntity.ok();
		if (page.nextId() != null) response.header("X-Next-Station-Id", page.nextId());
		return response.body(page.rows());
	}
	// 현재 위치 기준 가까운 충전소 조회
	@ResponseBody
	@GetMapping("/nearby")
	public List<Map<String, Object>> selectNearbyStations(@RequestParam("lat") double lat, @RequestParam("lng") double lng) {
		return mService.selectNearbyStations(lat, lng);
	}
	// 충전소 상세 정보 및 회원별 호환 여부 조회
	@GetMapping("/stationDetail")
	public ResponseEntity<Maps> getStationDetail(
			@RequestParam("statId") String statId,
			@SessionAttribute(name = "loginUser", required = false) Member loginUser) {
		String type = loginUser == null ? null : loginUser.getConnectorType();
		Maps data = mService.getStationDetail(statId, type);
		if (data == null) return ResponseEntity.notFound().build();
		return ResponseEntity.ok().header("Cache-Control", "private, no-store").body(data);
	}
	// 현재 위치에서 충전소까지 자동차 경로 조회
	@ResponseBody
	@PostMapping("/route")
	public Map<String, Object> getRoute(
			@RequestParam("statId") String statId,
			@RequestParam("lat") double lat,
			@RequestParam("lng") double lng) {
		return mService.getRoute(statId, lat, lng);
	}
}