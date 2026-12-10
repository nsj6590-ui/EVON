package kh.evion.map.model.vo;

import java.util.ArrayList;
import java.util.List;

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
	// API 충전소 상세 정보
	private String addr;
	private String addrDetail;
	private String location;
	private String useTime;
	private String busiNm;
	private String bnm;
	private String busiCall;
	private String parkingFree;
	private String limitYn;
	private String limitDetail;
	private String note;
	private String floorNum;
	private String floorType;
	// 충전기 상태 집계
	private Integer total;
	private Integer availableCount;
	private Integer blockedCount;
	private Integer unknownCount;
	private String availability = "UNKNOWN";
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
		private String availability = "UNKNOWN";
		private String statUpdDt;
		private String lastTsdt;
		private String lastTedt;
		private String nowTsdt;
		private String year;
		private String trafficYn;
		private String addrDetail;
		private String location;
		private String floorNum;
		private String floorType;
		private String useTime;
		private String parkingFree;
		private String limitYn;
		private String limitDetail;
		private String note;
		private String busiNm;
		private String bnm;
		private String busiCall;
		private String addr;
	}
}