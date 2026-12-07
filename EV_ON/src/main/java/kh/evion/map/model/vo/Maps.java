package kh.evion.map.model.vo;

import java.util.ArrayList;
import java.util.List;

import kh.evion.charge.model.vo.Station;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Maps {

	// DB 충전소 정보
	private Station station;

	// API 충전소 상세 정보
	private String addr;
	private String useTime;
	private String busiNm;
	private String parkingFree;
	private String limitYn;
	private String floorNum;
	private String floorType;

	// 충전기 상태 집계
	private Integer total;
	private Integer availableCount;
	private String availability = "UNKNOWN";
	private boolean fresh;

	// 충전기 목록
	private List<Charger> chargers = new ArrayList<>();

	// 개별 충전기 정보
	@Setter
	@Getter
	@NoArgsConstructor
	@AllArgsConstructor
	@ToString
	public static class Charger {
		private String chgerId;
		private String chgerType;
		private String output;
		private String method;
		private String stat;
		private String statUpdDt;
	}
}