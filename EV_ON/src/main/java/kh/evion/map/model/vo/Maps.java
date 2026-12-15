package kh.evion.map.model.vo;
import java.util.ArrayList;
import java.util.List;
import kh.evion.charge.model.vo.Station;
import lombok.Getter;
import lombok.Setter;
// 충전소 상세 정보
@Getter
@Setter
public class Maps {
	// 충전소 위치 및 운영 정보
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
	// 충전기 상태별 대수
	private Integer total;
	private Integer availableCount;
	private Integer blockedCount;
	private Integer unknownCount;
	private String availability = "UNKNOWN";
	// 회원 차량 호환 대수
	private Integer compatibleCount;
	private Integer compatibleAvailableCount;
	private Integer compatibilityUnknownCount;
	// 충전기 목록
	private final List<Charger> chargers = new ArrayList<>();
	// 충전소명 검색 결과 및 다음 페이지 기준 ID
	public record SearchPage(List<Station> rows, String nextId) {}
	// 개별 충전기 정보
	@Getter
	@Setter
	public static class Charger {
		// 규격 및 상태
		private String chgerId;
		private String chgerType;
		private String output;
		private String method;
		private String stat;
		private String availability = "UNKNOWN";
		private Boolean compatible;
		// 충전 이력 및 설치 정보
		private String statUpdDt;
		private String lastTsdt;
		private String lastTedt;
		private String nowTsdt;
		private String year;
		private String trafficYn;
		// 충전기별 위치 및 운영 정보
		private String addr;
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
	}
}