package kh.evion.map.model.service;
import java.io.StringReader;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import kh.evion.charge.model.vo.Station;
import kh.evion.common.util.ConnectorUtil;
import kh.evion.map.model.mapper.MapMapper;
import kh.evion.map.model.vo.Maps;
import lombok.RequiredArgsConstructor;
// 지도 조회 및 외부 API 연동
@Service
@RequiredArgsConstructor
public class MapService {
	private static final int SEARCH_PAGE_SIZE = 20;
	private final MapMapper mapper;
	private final RestClient restClient = createRestClient();
	// 충전기 정보 및 길찾기 인증
	@Value("${evon.charger.service-key}")
	private String serviceKey;
	@Value("${NAVER_MAP_CLIENT_ID:}")
	private String naverClientId;
	@Value("${NAVER_MAP_CLIENT_SECRET:}")
	private String naverClientSecret;
	// API 연결 및 응답 대기 시간
	private static RestClient createRestClient() {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(3000);
		factory.setReadTimeout(5000);
		return RestClient.builder()
				.requestFactory(factory)
				.build();
	}
	// 지도 범위 내 충전소 조회
	public List<Map<String, Object>> selectStationsInArea(double south, double north, double west, double east, int zoom, Set<String> compatibleTypes) {
		return mapper.selectStationsInArea(south, north, west, east, zoom, compatibleTypes);
	}
	// 확대 단계별 지역 집계
	public List<Map<String, Object>> selectRegionCounts(String level, Set<String> compatibleTypes) {
		return mapper.selectRegionCounts(level, compatibleTypes);
	}
	// 충전소명 검색 및 다음 페이지 확인
	public Maps.SearchPage searchStation(String keyword, String after, Set<String> compatibleTypes) {
		List<Station> rows = mapper.searchStation(keyword, after, SEARCH_PAGE_SIZE + 1, compatibleTypes);
		if (rows.size() <= SEARCH_PAGE_SIZE) return new Maps.SearchPage(rows, null);
		List<Station> page = rows.subList(0, SEARCH_PAGE_SIZE);
		return new Maps.SearchPage(page, page.getLast().getStatId());
	}
	// 현재 위치 기준 가까운 충전소 조회
	public List<Map<String, Object>> selectNearbyStations(double lat, double lng) {
		if (!validCoordinates(lat, lng)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "현재 위치 좌표 오류");
		// 1km부터 8km까지 조회 범위 확대
		for (int radius = 1000; radius <= 8000; radius *= 2) {
			double angle = (radius + 1.0) / 6371000;
			double latDelta = Math.toDegrees(angle);
			double south = Math.max(-90, lat - latDelta), north = Math.min(90, lat + latDelta);
			double lngDelta = south == -90 || north == 90 ? 180 : Math.toDegrees(Math.asin(Math.min(1, Math.sin(angle) / Math.cos(Math.toRadians(lat)))));
			double west = lng - lngDelta, east = lng + lngDelta;
			if (west < -180 || east > 180) { west = -180; east = 180; }
			List<Map<String, Object>> rows = mapper.selectNearbyStations(lat, lng, south, north, west, east);
			if (rows.size() == 5 && rows.get(4).get("distance") instanceof Number distance && distance.doubleValue() <= radius) return rows;
		}
		// 주변 조회 결과 부족 시 전체 범위 조회
		return mapper.selectNearbyStations(lat, lng, -90, 90, -180, 180);
	}
	// 네이버 Directions 5 자동차 경로 조회
	public Map<String, Object> getRoute(String statId, double lat, double lng) {
		if (!validCoordinates(lat, lng)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "출발지 좌표 오류");
		}
		Station station = mapper.selectStationById(statId);
		if (station == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "충전소 없음");
		}
		if (!validCoordinates(station.getLat(), station.getLng())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "목적지 좌표 오류");
		}
		if (naverClientId.isBlank() || naverClientSecret.isBlank()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "길찾기 인증 설정 필요");
		}
		Map<String, Object> response;
		try {
			response = restClient.get()
					.uri(uri -> uri.scheme("https")
							.host("maps.apigw.ntruss.com")
							.path("/map-direction/v1/driving")
							.queryParam("start", lng + "," + lat)
							.queryParam("goal", station.getLng() + "," + station.getLat())
							.queryParam("option", "traoptimal")
							.build())
					.header("x-ncp-apigw-api-key-id", naverClientId.trim())
					.header("x-ncp-apigw-api-key", naverClientSecret.trim())
					.retrieve()
					.body(new ParameterizedTypeReference<Map<String, Object>>() {});
		} catch (RestClientException e) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "길찾기 API 조회 실패");
		}
		if (response == null || !(response.get("code") instanceof Number code)) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "길찾기 응답 오류");
		}
		if (code.intValue() != 0) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "자동차 경로 없음");
		}
		// 경로 좌표 및 거리·소요 시간 확인
		if (!(response.get("route") instanceof Map<?, ?> routes)
				|| !(routes.get("traoptimal") instanceof List<?> options) || options.isEmpty()
				|| !(options.getFirst() instanceof Map<?, ?> route)
				|| !(route.get("path") instanceof List<?> path) || path.size() < 2
				|| !(route.get("summary") instanceof Map<?, ?> summary)
				|| !(summary.get("distance") instanceof Number distance) || distance.longValue() < 0
				|| !(summary.get("duration") instanceof Number duration) || duration.longValue() < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "길찾기 응답 오류");
		}
		return Map.of("path", path, "distance", distance.longValue(), "duration", duration.longValue());
	}
	// 위도 및 경도 유효성 확인
	private boolean validCoordinates(double lat, double lng) {
		return Double.isFinite(lat) && Math.abs(lat) <= 90
				&& Double.isFinite(lng) && Math.abs(lng) <= 180;
	}
	// 충전소 등록 여부 및 상세 정보 조회
	public Maps getStationDetail(String statId, String connectorType) {
		Station station = mapper.selectStationById(statId);
		return station == null ? null : loadChargerDetail(station.getStatId(), connectorType);
	}
	// 한국환경공단 충전기 정보 조회
	private String requestChargerInfo(String statId, int pageNo) {
		return restClient.get()
				.uri(uri -> uri
						.scheme("https")
						.host("apis.data.go.kr")
						.path("/B552584/EvCharger/getChargerInfo")
						.queryParam("ServiceKey", "{key}")
						.queryParam("statId", statId)
						.queryParam("pageNo", pageNo)
						.queryParam("numOfRows", 100)
						.queryParam("dataType", "XML")
						.build(serviceKey.trim()))
				.retrieve()
				.body(String.class);
	}
	// 충전기 목록 및 대표 운영 정보
	private Maps loadChargerDetail(String statId, String connectorType) {
		Maps data = new Maps();
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
			DocumentBuilder builder = factory.newDocumentBuilder();
			Set<String> chargerIds = new HashSet<>();
			int pageNo = 1, received = 0, totalCount;
			do {
				String response = requestChargerInfo(statId, pageNo++);
				Element root = builder.parse(new InputSource(new StringReader(response))).getDocumentElement();
				if (!"00".equals(getText(root, "resultCode"))) {
					throw new IllegalStateException("충전기 API 응답 오류");
				}
				totalCount = Integer.parseInt(getText(root, "totalCount"));
				NodeList items = root.getElementsByTagName("item");
				if (items.getLength() == 0 && received < totalCount) {
					throw new IllegalStateException("충전기 조회 결과 누락");
				}
				for (int i = 0; i < items.getLength(); i++) {
					Element item = (Element) items.item(i);
					if (!statId.equals(getText(item, "statId"))) {
						throw new IllegalStateException("충전소 ID 불일치");
					}
					// 버스 전용·삭제·중복 충전기 제외
					String chgerType = getText(item, "chgerType");
					if ("11".equals(chgerType) || "Y".equals(getText(item, "delYn"))) continue;
					String chgerId = getText(item, "chgerId");
					if (chgerId == null) throw new IllegalStateException("충전기 ID 누락");
					if (chargerIds.add(chgerId)) data.getChargers().add(readCharger(item, chgerId, chgerType));
				}
				received += items.getLength();
			} while (received < totalCount);
		} catch (Exception e) {
			// 조회 실패 시 부분 결과 폐기
			System.err.println("충전기 정보 조회 실패: " + statId + " (" + e.getClass().getSimpleName() + ")");
			if (e instanceof IllegalStateException) System.err.println("오류 내용: " + e.getMessage());
			return new Maps();
		}
		if (!data.getChargers().isEmpty()) copyStationInfo(data, data.getChargers().getFirst());
		summarizeChargers(data, connectorType);
		return data;
	}
	// 개별 충전기 정보 변환
	private Maps.Charger readCharger(Element item, String chgerId, String chgerType) {
		Maps.Charger charger = new Maps.Charger();
		charger.setChgerId(chgerId);
		charger.setChgerType(chgerType);
		charger.setOutput(getText(item, "output"));
		charger.setMethod(getText(item, "method"));
		charger.setStat(getText(item, "stat"));
		charger.setStatUpdDt(getText(item, "statUpdDt"));
		charger.setLastTsdt(getText(item, "lastTsdt"));
		charger.setLastTedt(getText(item, "lastTedt"));
		charger.setNowTsdt(getText(item, "nowTsdt"));
		charger.setYear(getText(item, "year"));
		charger.setTrafficYn(getText(item, "trafficYn"));
		charger.setAddrDetail(getText(item, "addrDetail"));
		charger.setLocation(getText(item, "location"));
		charger.setFloorNum(getText(item, "floorNum"));
		charger.setFloorType(getText(item, "floorType"));
		charger.setUseTime(getText(item, "useTime"));
		charger.setParkingFree(getText(item, "parkingFree"));
		charger.setLimitYn(getText(item, "limitYn"));
		charger.setLimitDetail(getText(item, "limitDetail"));
		charger.setNote(getText(item, "note"));
		charger.setBusiNm(getText(item, "busiNm"));
		charger.setBnm(getText(item, "bnm"));
		charger.setBusiCall(getText(item, "busiCall"));
		charger.setAddr(getText(item, "addr"));
		return charger;
	}
	// 첫 유효 충전기의 대표 운영 정보
	private void copyStationInfo(Maps station, Maps.Charger charger) {
		station.setAddr(charger.getAddr());
		station.setAddrDetail(charger.getAddrDetail());
		station.setLocation(charger.getLocation());
		station.setUseTime(charger.getUseTime());
		station.setBusiNm(charger.getBusiNm());
		station.setBnm(charger.getBnm());
		station.setBusiCall(charger.getBusiCall());
		station.setParkingFree(charger.getParkingFree());
		station.setLimitYn(charger.getLimitYn());
		station.setLimitDetail(charger.getLimitDetail());
		station.setNote(charger.getNote());
		station.setFloorNum(charger.getFloorNum());
		station.setFloorType(charger.getFloorType());
	}
	// 충전 가능 여부 및 차량 호환 대수 집계
	private void summarizeChargers(Maps data, String connectorType) {
		Set<String> types = ConnectorUtil.getCompatibleTypes(connectorType);
		int available = 0, blocked = 0;
		int compatible = 0, compatibleAvailable = 0, compatibilityUnknown = 0;
		for (Maps.Charger charger : data.getChargers()) {
			String stat = charger.getStat();
			boolean ready = "2".equals(stat);
			if (ready) {
				available++;
				charger.setAvailability("AVAILABLE");
			} else if ("3".equals(stat) || "4".equals(stat) || "5".equals(stat) || "6".equals(stat)) {
				blocked++;
				charger.setAvailability("BLOCKED");
			}
			if (types.isEmpty()) continue;
			String type = charger.getChgerType();
			if (!ConnectorUtil.isValidCharger(type)) {
				compatibilityUnknown++;
				continue;
			}
			boolean matches = types.contains(type);
			charger.setCompatible(matches);
			if (matches) {
				compatible++;
				if (ready) compatibleAvailable++;
			}
		}
		int total = data.getChargers().size();
		data.setTotal(total);
		data.setAvailableCount(available);
		data.setBlockedCount(blocked);
		data.setUnknownCount(total - available - blocked);
		if (available > 0) data.setAvailability("AVAILABLE");
		else if (total > 0 && blocked == total) data.setAvailability("BLOCKED");
		if (!types.isEmpty()) {
			data.setCompatibleCount(compatible);
			data.setCompatibleAvailableCount(compatibleAvailable);
			data.setCompatibilityUnknownCount(compatibilityUnknown);
		}
	}
	// XML 항목 추출
	private String getText(Element element, String name) {
		NodeList nodes = element.getElementsByTagName(name);
		if (nodes.getLength() == 0) {
			return null;
		}
		String value = nodes.item(0).getTextContent().trim();
		return value.isEmpty() ? null : value;
	}
}