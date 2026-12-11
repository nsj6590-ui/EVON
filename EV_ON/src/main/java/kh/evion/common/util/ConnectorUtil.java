package kh.evion.common.util;

import java.util.Map;
import java.util.Set;

public class ConnectorUtil {
    private static final Map<String, Set<String>> COMPATIBLE_TYPES = Map.of(
        "01", Set.of("01", "03", "05", "06"),
        "02", Set.of("02"),
        "04", Set.of("02", "04", "05", "06", "10"),
        "07", Set.of("03", "06", "07"),
        "08", Set.of("08"),
        "09", Set.of("09", "10")
    );

    private static final Set<String> CHARGER_TYPES = Set.of(
        "01", "02", "03", "04", "05",
        "06", "07", "08", "09", "10"
    );

    public static boolean isValidConnector(String connectorType) {
        return connectorType != null && COMPATIBLE_TYPES.containsKey(connectorType);
    }

    public static boolean isValidCharger(String chgerType) {
        return chgerType != null && CHARGER_TYPES.contains(chgerType);
    }

    public static boolean isCompatible(String connectorType, String chgerType) {
        if(!isValidConnector(connectorType) || !isValidCharger(chgerType)) {
            return false;
        }
        return COMPATIBLE_TYPES.get(connectorType).contains(chgerType);
    }
    
    public static Set<String> getCompatibleTypes(String connectorType) {
        if(!isValidConnector(connectorType)) {
            return Set.of();
        }
        return COMPATIBLE_TYPES.get(connectorType);
    }
}