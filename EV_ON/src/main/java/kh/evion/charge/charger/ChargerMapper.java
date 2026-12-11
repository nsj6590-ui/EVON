package kh.evion.charge.charger;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChargerMapper {

    int mergeCharger(Charger charger);

}