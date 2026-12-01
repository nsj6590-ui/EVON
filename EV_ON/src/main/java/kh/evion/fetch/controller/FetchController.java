package kh.evion.fetch.controller;

import java.util.HashMap;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import kh.evion.member.model.service.MemberService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/member")
public class FetchController {
	
	private final MemberService mService;
	
	@GetMapping("idNickname")
	public int checkValue(@RequestParam HashMap<String, String> map) {
		int result = mService.checkValue(map);
		return result;
	}
}
