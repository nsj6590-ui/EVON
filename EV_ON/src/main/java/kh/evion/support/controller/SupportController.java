package kh.evion.support.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/support")
public class SupportController {
	
	@GetMapping("/partnership")
	public String partnership() {
		return "views/support/partnership";
	}
	
	@GetMapping("/customercenter")
	public String customerCenter(){
		return "views/support/customerCenter";
	}
	
	@GetMapping("/contact")
	public String contact() {
		return "views/support/contact";
	}
	
	@GetMapping("/operationpolicy")
	public String operationPolicy() {
		return "views/support/operationPolicy";
	}

}
