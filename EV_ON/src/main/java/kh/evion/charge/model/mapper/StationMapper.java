package kh.evion.charge.model.mapper;

import org.apache.ibatis.annotations.Mapper;

import kh.evion.charge.model.vo.Station;

@Mapper
public interface StationMapper {

    int mergeStation(Station station);

}