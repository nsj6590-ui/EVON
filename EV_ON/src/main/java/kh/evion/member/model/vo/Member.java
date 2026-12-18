package kh.evion.member.model.vo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Member {
	private String id;
	private String pwd;
	private String name;
	private String phone;
	private String birthDate;
	private String gender;
	private String email;
	private String nickName;
	private String connectorType;
	private String profile;
	private String isAdmin;
}
