package kh.evion.charge.model.vo;

import java.util.ArrayList;

public record StationPage(
    int totalCount,
    ArrayList<Station> stations) {
}