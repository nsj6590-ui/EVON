package kh.evion.member.model.mapper;

import org.apache.ibatis.annotations.Mapper;

import kh.evion.member.model.vo.Member;

@Mapper
public interface MemberMapper {

	int insertMember(Member m);
}
