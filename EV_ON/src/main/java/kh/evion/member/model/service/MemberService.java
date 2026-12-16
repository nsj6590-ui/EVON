package kh.evion.member.model.service;

import java.util.HashMap;
import java.util.List;

import org.springframework.stereotype.Service;

import kh.evion.charge.model.vo.Station;
import kh.evion.member.model.mapper.MemberMapper;
import kh.evion.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MemberService {

	private final MemberMapper mapper;

	public int insertMember(Member m) {
		return mapper.insertMember(m);
	}

	public int checkValue(HashMap<String, String> map) {
		return mapper.checkValue(map);
	}

	public String findId(HashMap<String, String> map) {
		return mapper.findId(map);
	}

	public int findPwd(HashMap<String, String> map) {
		return mapper.findPwd(map);
	}

	public int resetPwd(HashMap<String, String> map) {
		return mapper.resetPwd(map);
	}

	public Member login(HashMap<String, String> map) {
		return mapper.login(map);
	}

	public int updateProfile(Member m) {
		return mapper.updateProfile(m);
	}

	public int updateMember(Member m) {
		return mapper.updateMember(m);
	}

	public int deleteMember(String id) {
		return mapper.deleteMember(id);
	}

	public int udpatePassword(HashMap<String, String> map) {
		return mapper.updatePassword(map);
	}

	public List<Station> selectFavorites(String id) {
		return mapper.selectFavorites(id);
	}

	public int FavoriteStation(HashMap<String, String> map) {
		if(mapper.checkFavorite(map) > 0) {
	        int result = mapper.deleteFavorite(map);
	        return result > 0 ? 0 : -3;
	    }
	    if(mapper.countFavorite(map.get("id")) >= 10) {
	        return -1;
	    }
	    int result = mapper.insertFavorite(map);
	    return result > 0 ? 1 : -3;
	}

//	public int checkFavorite(HashMap<String, String> map) {
//		return mapper.checkFavorite(map);
//	}

	public int deleteFavorite(HashMap<String, String> map) {
		return mapper.deleteFavorite(map);
	}
	
	public String checkMemberStatus(String id) {
	    return mapper.checkMemberStatus(id);
	}
}
