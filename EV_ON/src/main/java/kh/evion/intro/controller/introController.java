package kh.evion.intro.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/intro")
public class introController {
	
	@GetMapping("")
	public String intro() {
		return "views/intro/intro";
	}
}
