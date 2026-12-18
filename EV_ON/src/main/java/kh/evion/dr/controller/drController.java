package kh.evion.dr.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class drController {
	
	@GetMapping("dr")
	public String dr() {
		return "views/dr/dr";
	}
}
