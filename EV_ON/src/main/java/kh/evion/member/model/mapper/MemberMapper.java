package kh.evion.member.model.mapper;

import java.util.HashMap;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import kh.evion.charge.model.vo.Station;
import kh.evion.member.model.vo.Member;

@Mapper
public interface MemberMapper {

	int insertMember(Member m);

	int checkValue(HashMap<String, String> map);

	String findId(HashMap<String, String> map);

	int findPwd(HashMap<String, String> map);

	int resetPwd(HashMap<String, String> map);

	Member login(HashMap<String, String> map);

	int updateProfile(Member m);

	int updateMember(Member m);

	int deleteMember(String id);

	int updatePassword(HashMap<String, String> map);

	List<Station> selectFavorites(String id);

	int checkFavorite(HashMap<String, String> map);

	int deleteFavorite(HashMap<String, String> map);

	int countFavorite(String string);

	int insertFavorite(HashMap<String, String> map);
	
	String checkMemberStatus(String id);
}
