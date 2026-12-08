package kh.evion.map.model.mapper;

import java.util.List;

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
	Station selectStationById(@Param("statId") String statId);
	List<Station> searchStation(@Param("keyword") String keyword);
}