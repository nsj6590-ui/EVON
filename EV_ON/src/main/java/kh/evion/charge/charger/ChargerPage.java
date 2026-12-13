package kh.evion.charge.charger;

import java.util.List;

public record ChargerPage(
        List<Charger> chargers,
        int totalCount
) {
}