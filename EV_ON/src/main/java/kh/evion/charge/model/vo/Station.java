package kh.evion.charge.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Station {
	private String statId;
	private String statNm;
	private double lat;
	private double lng;
	private String zcode;

}
