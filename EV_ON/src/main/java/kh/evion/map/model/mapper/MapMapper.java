package kh.evion.map.model.mapper;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import kh.evion.charge.model.vo.Station;
// 지도 데이터 조회
@Mapper
public interface MapMapper {
	// 지도 범위 내 충전소 및 충전기 대수 조회
	List<Map<String, Object>> selectStationsInArea(
			@Param("south") double south,
			@Param("north") double north,
			@Param("west") double west,
			@Param("east") double east,
			@Param("zoom") int zoom,
			@Param("compatibleTypes") Set<String> compatibleTypes);
	// 지역별 충전소 수 및 대표 좌표 조회
	List<Map<String, Object>> selectRegionCounts(
			@Param("level") String level,
			@Param("compatibleTypes") Set<String> compatibleTypes);
	// 충전소명 검색
	List<Station> searchStation(
			@Param("keyword") String keyword,
			@Param("after") String after,
			@Param("rowLimit") int rowLimit,
			@Param("compatibleTypes") Set<String> compatibleTypes);
	// 현재 위치 기준 가까운 충전소 조회
	List<Map<String, Object>> selectNearbyStations(@Param("lat") double lat, @Param("lng") double lng, @Param("south") double south, @Param("north") double north, @Param("west") double west, @Param("east") double east);
	// 충전소 ID 및 좌표 조회
	Station selectStationById(@Param("statId") String statId);
}