package kh.evion.charge.charger;

import java.math.BigDecimal;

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
public class Charger {

    private String statId;
    private String chgerId;
    private String chgerType;
    private String location;
    private String method;
    private String installYear;
    private String floorNum;
    private String floorType;
    private BigDecimal outputKw;
}