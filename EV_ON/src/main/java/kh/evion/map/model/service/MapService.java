package kh.evion.map.model.service;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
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
	public List<Station> selectStationsInArea(double south, double north, double west, double east) {
		return mapper.selectStationsInArea(south, north, west, east);
	}

	// 충전소명 검색
	public List<Station> searchStation(String keyword) {
		return mapper.searchStation(keyword);
	}

	// 지도 범위 내 충전소 및 충전기 정보 조회
	public List<Maps> selectStationsWithChargers(double south, double north, double west, double east) {
		List<Station> stations = selectStationsInArea(south, north, west, east);
		List<Maps> result = new ArrayList<>();

		for (Station station : stations) {
			Maps data = getStationDetail(station);

			if (data != null) {
				result.add(data);
			}
		}

		return result;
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

	// 충전소 정보와 충전기 정보 통합
	private Maps getStationDetail(Station station) {
		Maps data = new Maps();
		data.setStation(station);

		try {
			int pageNo = 1;
			int totalCount;
			int received = 0;

			Set<String> chargerIds = new HashSet<>();

			do {
				String response = requestChargerInfo(station.getStatId(), pageNo);

				DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
				factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
				factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
				factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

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
					if (!station.getStatId().equals(getText(item, "statId"))) {
						throw new IllegalStateException("충전소 ID 불일치");
					}

					// 버스 전용 및 삭제된 충전기 제외
					if ("11".equals(getText(item, "chgerType"))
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

					// 충전소 대표 상세 정보
					if (data.getChargers().isEmpty()) {
						data.setAddr(getText(item, "addr"));
						data.setUseTime(getText(item, "useTime"));
						data.setBusiNm(getText(item, "busiNm"));
						data.setParkingFree(getText(item, "parkingFree"));
						data.setLimitYn(getText(item, "limitYn"));
						data.setFloorNum(getText(item, "floorNum"));
						data.setFloorType(getText(item, "floorType"));
					}

					Charger charger = new Charger();

					charger.setChgerId(chgerId);
					charger.setChgerType(getText(item, "chgerType"));
					charger.setOutput(getText(item, "output"));
					charger.setMethod(getText(item, "method"));
					charger.setStat(getText(item, "stat"));
					charger.setStatUpdDt(getText(item, "statUpdDt"));

					data.getChargers().add(charger);
				}

				received += items.getLength();
				pageNo++;

			} while (received < totalCount);

			// 버스 전용 또는 삭제된 충전기만 있는 충전소 제외
			if (received > 0 && data.getChargers().isEmpty()) {
				return null;
			}

			checkAvailability(data);

		} catch (Exception e) {
			// API 조회에 실패해도 DB의 충전소 위치는 유지
			System.err.println("충전기 정보 조회 실패: " + station.getStatId());
			System.err.println("오류 유형: " + e.getClass().getSimpleName());

			if (e instanceof IllegalStateException) {
				System.err.println("오류 내용: " + e.getMessage());
			}
			data = new Maps();
			data.setStation(station);
		}

		return data;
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
			} else if ("3".equals(stat)
					|| "4".equals(stat)
					|| "5".equals(stat)
					|| "6".equals(stat)) {
				blocked++;
			}
		}

		boolean known = total > 0 && available + blocked == total;

		data.setTotal(total);
		data.setAvailableCount(known ? available : null);
		data.setFresh(known);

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
}