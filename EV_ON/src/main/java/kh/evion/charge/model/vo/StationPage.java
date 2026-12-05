package kh.evion.charge.model.vo;

import java.util.ArrayList;
import kh.evion.charge.model.vo.StationPage;
public record StationPage(
    int totalCount,
    ArrayList<Station> stations) {
}