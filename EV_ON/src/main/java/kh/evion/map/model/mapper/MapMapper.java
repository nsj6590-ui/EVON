package kh.evion.map.model.mapper;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import kh.evion.charge.model.vo.Station;

@Mapper
public interface MapMapper {
	List<Station> selectStationsInArea(
		@Param("south") double south,
		@Param("north") double north,
		@Param("west") double west,
		@Param("east") double east,
		@Param("zoom") int zoom
	);
	List<Map<String, Object>> selectRegionCounts();
	Station selectStationById(@Param("statId") String statId);
	List<Station> searchStation(
		@Param("keyword") String keyword,
		@Param("after") String after,
		@Param("rowLimit") int rowLimit
	);
	
	List<Station> selectStationsInArea(
		    @Param("south") double south,
		    @Param("north") double north,
		    @Param("west") double west,
		    @Param("east") double east,
		    @Param("zoom") int zoom,
		    @Param("compatibleTypes") Set<String> compatibleTypes
		);

		List<Map<String, Object>> selectRegionCounts(
		    @Param("compatibleTypes") Set<String> compatibleTypes
		);

		List<Station> searchStation(
		    @Param("keyword") String keyword,
		    @Param("after") String after,
		    @Param("rowLimit") int rowLimit,
		    @Param("compatibleTypes") Set<String> compatibleTypes
		);
}