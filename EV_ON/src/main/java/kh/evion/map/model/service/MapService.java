package kh.evion.map.model.service;

import java.io.StringReader;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import kh.evion.charge.model.vo.Station;
import kh.evion.map.model.mapper.MapMapper;
import kh.evion.map.model.vo.Maps;
import kh.evion.map.model.vo.Maps.Charger;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MapService {
	private final MapMapper mapper;
	@Value("${evon.charger.service-key}")
	private String serviceKey;
	// 길찾기 인증 정보는 서버 환경변수에서 읽음
	@Value("${NAVER_MAP_CLIENT_ID:}")
	private String naverClientId;
	@Value("${NAVER_MAP_CLIENT_SECRET:}")
	private String naverClientSecret;
	private final RestClient restClient = createRestClient();
	// API 연결 및 응답 대기 시간 설정
	private static RestClient createRestClient() {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(3000);
		factory.setReadTimeout(5000);
		return RestClient.builder()
				.requestFactory(factory)
				.build();
	}
	// 지도 범위 내 충전소 조회
	public List<Station> selectStationsInArea(double south, double north, double west, double east, int zoom) {
		return mapper.selectStationsInArea(south, north, west, east, zoom);
	}
	// 시·도별 충전소 수 조회
	public List<Map<String, Object>> selectRegionCounts() {
		return mapper.selectRegionCounts();
	}
	// 충전소명 검색
	public List<Station> searchStation(String keyword, String after, int rowLimit) {
		return mapper.searchStation(keyword, after, rowLimit);
	}
	// 출발지 좌표와 DB의 충전소 좌표로 Directions 5 경로 조회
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
			// 외부 API 인증 정보나 응답 본문을 사용자에게 노출하지 않음
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "길찾기 API 조회 실패");
		}
		if (response == null || !(response.get("code") instanceof Number code)) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "길찾기 응답 오류");
		}
		if (code.intValue() != 0) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "자동차 경로 없음");
		}
		// 화면에 필요한 경로 좌표, 거리(m), 시간(ms)만 반환
		if (!(response.get("route") instanceof Map<?, ?> routes)
				|| !(routes.get("traoptimal") instanceof List<?> options) || options.isEmpty()
				|| !(options.get(0) instanceof Map<?, ?> route)
				|| !(route.get("path") instanceof List<?> path) || path.size() < 2
				|| !(route.get("summary") instanceof Map<?, ?> summary)
				|| !(summary.get("distance") instanceof Number distance) || distance.longValue() < 0
				|| !(summary.get("duration") instanceof Number duration) || duration.longValue() < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "길찾기 응답 오류");
		}
		return Map.of("path", path, "distance", distance.longValue(), "duration", duration.longValue());
	}
	private boolean validCoordinates(double lat, double lng) {
		return Double.isFinite(lat) && Math.abs(lat) <= 90
				&& Double.isFinite(lng) && Math.abs(lng) <= 180;
	}
	// 선택한 충전소의 상세 정보만 API 조회
	public Maps getStationDetail(String statId) {
		Station station = mapper.selectStationById(statId);
		return station == null ? null : loadChargerDetail(station.getStatId());
	}
	// 충전소 ID를 이용한 충전기 API 호출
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
	// 선택한 충전소의 운영 정보와 충전기 목록 조회
	private Maps loadChargerDetail(String statId) {
		Maps data = new Maps();
		try {
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
			factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
			int pageNo = 1;
			int totalCount;
			int received = 0;
			Set<String> chargerIds = new HashSet<>();
			do {
				String response = requestChargerInfo(statId, pageNo);
				Document doc = factory.newDocumentBuilder()
						.parse(new InputSource(new StringReader(response)));
				Element root = doc.getDocumentElement();
				if (!"00".equals(getText(root, "resultCode"))) {
					throw new IllegalStateException("충전기 API 응답 오류");
				}
				totalCount = Integer.parseInt(getText(root, "totalCount"));
				NodeList items = doc.getElementsByTagName("item");
				if (items.getLength() == 0 && received < totalCount) {
					throw new IllegalStateException("충전기 조회 결과 누락");
				}
				for (int i = 0; i < items.getLength(); i++) {
					Element item = (Element) items.item(i);
					// 요청한 충전소의 정보인지 확인
					if (!statId.equals(getText(item, "statId"))) {
						throw new IllegalStateException("충전소 ID 불일치");
					}
					// 버스 전용 및 삭제된 충전기 제외
					String chgerType = getText(item, "chgerType");
					if ("11".equals(chgerType)
							|| "Y".equals(getText(item, "delYn"))) {
						continue;
					}
					String chgerId = getText(item, "chgerId");
					if (chgerId == null) {
						throw new IllegalStateException("충전기 ID 누락");
					}
					// 중복 충전기 제외
					if (!chargerIds.add(chgerId)) {
						continue;
					}
					Charger charger = new Charger();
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
					if (data.getChargers().isEmpty()) copyStationInfo(data, charger);
					data.getChargers().add(charger);
				}
				received += items.getLength();
				pageNo++;
			} while (received < totalCount);
			// 제외 후 남은 충전기를 기준으로 집계
			checkAvailability(data);
		} catch (Exception e) {
			// 실패한 상세 조회의 부분 결과를 버리고 미확인으로 반환
			System.err.println("충전기 정보 조회 실패: " + statId);
			System.err.println("오류 유형: " + e.getClass().getSimpleName());

			if (e instanceof IllegalStateException) {
				System.err.println("오류 내용: " + e.getMessage());
			}
			data = new Maps();
		}
		return data;
	}
	// 필터를 통과한 첫 충전기의 운영 정보를 충전소 대표값으로 사용
	private void copyStationInfo(Maps station, Charger charger) {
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
	// 충전기 상태 및 대수 집계
	private void checkAvailability(Maps data) {
		int available = 0;
		int blocked = 0;
		int total = data.getChargers().size();
		for (Charger charger : data.getChargers()) {
			String stat = charger.getStat();
			if ("2".equals(stat)) {
				available++;
				charger.setAvailability("AVAILABLE");
			} else if ("3".equals(stat)
					|| "4".equals(stat)
					|| "5".equals(stat)
					|| "6".equals(stat)) {
				blocked++;
				charger.setAvailability("BLOCKED");
			}
		}
		boolean known = total > 0 && available + blocked == total;
		data.setTotal(total);
		data.setAvailableCount(available);
		data.setBlockedCount(blocked);
		data.setUnknownCount(total - available - blocked);
		if (available > 0) {
			data.setAvailability("AVAILABLE");
		} else if (known) {
			data.setAvailability("BLOCKED");
		} else {
			data.setAvailability("UNKNOWN");
		}
	}
	// XML 항목의 값 추출
	private String getText(Element element, String name) {
		NodeList nodes = element.getElementsByTagName(name);
		if (nodes.getLength() == 0) {
			return null;
		}
		String value = nodes.item(0).getTextContent().trim();
		return value.isEmpty() ? null : value;
	}
	
	// 지도 범위 내 충전소 조회
	public List<Station> selectStationsInArea(double south, double north, double west, double east, int zoom, Set<String> compatibleTypes) {
	    return mapper.selectStationsInArea(south, north, west, east, zoom, compatibleTypes);
	}

	// 시·도별 충전소 수 조회
	public List<Map<String, Object>> selectRegionCounts(Set<String> compatibleTypes) {
	    return mapper.selectRegionCounts(compatibleTypes);
	}

	// 충전소명 검색
	public List<Station> searchStation(String keyword, String after, int rowLimit, Set<String> compatibleTypes) {
	    return mapper.searchStation(keyword, after, rowLimit, compatibleTypes);
	}
}