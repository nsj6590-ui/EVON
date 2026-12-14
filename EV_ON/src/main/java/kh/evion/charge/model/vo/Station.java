package kh.evion.charge.model.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Station {

    // 기존 충전소 기본정보
    private String statId;
    private String statNm;
    private double lat;
    private double lng;
    private String zcode;

    // 추가 충전소 상세정보
    private String addr;
    private String addrDetail;
    private String useTime;
    private String bnm;
    private String busiNm;
    private String busiCall;
    private String zscode;
    private String parkingFree;

    // 기존 5개 매개변수 생성자 유지
    public Station(
            String statId,
            String statNm,
            double lat,
            double lng,
            String zcode) {

        this.statId = statId;
        this.statNm = statNm;
        this.lat = lat;
        this.lng = lng;
        this.zcode = zcode;
    }
}
