package kh.evion.member.controller;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import kh.evion.member.model.service.MemberService;
import kh.evion.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/member")
public class MemberController {
	
	private final MemberService mService;
	private final BCryptPasswordEncoder bcrypt; 
	
	@GetMapping("/enroll")
	public String enroll() {
		return "views/member/enroll";
	}
	
	@PostMapping("/enroll")
	public String insertMember(@ModelAttribute Member m, @RequestParam("emailId") String emailId, @RequestParam("emailDomain") String emailDomain,
								RedirectAttributes ra, HttpSession session) {
		if(!emailId.trim().equals("")) {
			m.setEmail(emailId + "@" + emailDomain); 
		}
		
		m.setPwd(bcrypt.encode(m.getPwd()));
		
		String verifiedEmail = (String)session.getAttribute("verifiedEmail");
		Long verifiedEmailTime = (Long)session.getAttribute("verifiedEmailTime");
		
		if(verifiedEmail == null || !verifiedEmail.equals(m.getEmail())|| verifiedEmailTime == null || System.currentTimeMillis() >= verifiedEmailTime) {
			ra.addFlashAttribute("msg", "이메일 인증을 진행해주세요");
			return "redirect:/member/enroll";
		}
		
		int result = mService.insertMember(m);
		if(result > 0) {
			ra.addFlashAttribute("msg", "회원가입이 완료되었습니다.");
			return "redirect:/member/login";			
		} else {
			ra.addFlashAttribute("msg", "회원가입에 실패했습니다. 다시 시도해주세요.");
			return "redirect:/member/enroll";			
		}
	}
	
	@GetMapping("/login")
	public String login() {
		return "views/member/login";
	}
	
	@GetMapping("/findId")
	public String findId() {
		return "views/member/findId";
	}
	
	@GetMapping("/findPwd")
	public String findPwd() {
		return "views/member/findPwd";
	}
	
	@GetMapping("/findIdResult")
	public String findIdResult(HttpSession session, Model model) {
		String id = (String)session.getAttribute("id");
		String findIdEmail = (String)session.getAttribute("findIdEmail");
	    String verifiedEmail = (String)session.getAttribute("verifiedEmail");
	    Long verifiedEmailTime = (Long)session.getAttribute("verifiedEmailTime");

	    if(id == null || findIdEmail == null || !findIdEmail.equals(verifiedEmail)
	            || verifiedEmailTime == null || System.currentTimeMillis() >= verifiedEmailTime) {
	        return "redirect:/member/findId";
	    }

	    model.addAttribute("id", id);
		return "views/member/findIdResult";
	}
	
	@GetMapping("findPwdResult")
	public String findPwdResult(HttpSession session) {

	    String id = (String)session.getAttribute("id");
	    String findIdEmail = (String)session.getAttribute("findIdEmail");
	    String verifiedEmail = (String)session.getAttribute("verifiedEmail");
	    Long verifiedEmailTime = (Long)session.getAttribute("verifiedEmailTime");

	    if(id == null || findIdEmail == null || verifiedEmail == null || verifiedEmailTime == null) {
	        return "redirect:/member/findPwd";
	    }

	    if(!findIdEmail.equals(verifiedEmail)) {
	        return "redirect:/member/findPwd";
	    }

	    if(System.currentTimeMillis() >= verifiedEmailTime) {
	        return "redirect:/member/findPwd";
	    }

	    return "views/member/findPwdResult";
	}
	
	@GetMapping("logout")
	public String logout(HttpSession session) {
	    session.invalidate();
	    return "redirect:/";
	}
	
	@GetMapping("/myPage")
	public String myPage(HttpSession session, RedirectAttributes ra) {

	    if(session.getAttribute("loginUser") == null) {
	    	ra.addFlashAttribute("msg", "해당 페이지는 로그인해야 접속 가능합니다.");
	        return "redirect:/member/login";
	    }

	    return "views/member/myPage";
	}
	
	@GetMapping("editMember")
	public String editMember(HttpSession session, RedirectAttributes ra) {
		if(session.getAttribute("loginUser") == null) {
	    	ra.addFlashAttribute("msg", "해당 페이지는 로그인해야 접속 가능합니다.");
	        return "redirect:/member/login";
	    }
		return "views/member/editMember";
	}
}
