package kh.evion.board.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class BoardController {

	@GetMapping({"/community", "/board/list"})
	public String community() {
	    return "views/board/list";
	}
}