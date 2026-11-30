package kh.evion.member.model.service;

import org.springframework.stereotype.Service;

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
	
	
}
