package kh.evion.tips.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class TipsController {

	
	@GetMapping("/tips/lis")
	public String tipsList() {
		
		return "views/tips/list";
	}
}
