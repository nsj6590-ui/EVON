package kh.evion.fetch.controller;

import java.io.UnsupportedEncodingException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import kh.evion.charge.model.vo.Station;
import kh.evion.member.model.service.MemberService;
import kh.evion.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/member")
public class FetchController {
	
	private final MemberService mService;
	private final JavaMailSender mailSender;
	private final BCryptPasswordEncoder bcrypt;
	private static final SecureRandom secureRandom = new SecureRandom();
	private static final long EMAIL_SEND_INTERVAL = 60000L;
	private static final int EMAIL_AUTH_MAX_FAIL = 5;
	private static final long EMAIL_SEND_LIMIT_TIME = 300000L;
	private static final int EMAIL_SEND_MAX_COUNT = 5;
	
	@Value("${spring.mail.username}")
	private String mailUsername;
	
	@GetMapping("checkValue")
	public int checkValue(@RequestParam HashMap<String, String> map) {
		String column = map.get("column");
	    if("id".equals(column) || "nickName".equals(column) || "email".equals(column)) {
	        return mService.checkValue(map);
	    }
	    return 1;
	}
	
	@PostMapping("email")
	public int checkEmail(@RequestParam("email") String email, @RequestParam("purpose") String purpose, HttpSession session) {
		if(!"ENROLL".equals(purpose) && !"FIND_ID".equals(purpose) && !"FIND_PWD".equals(purpose) && !"EDIT_MEMBER".equals(purpose)) {
		    return 0;
		}
		if("FIND_PWD".equals(purpose) || "FIND_ID".equals(purpose)){
		    String sessionId = (String)session.getAttribute("id");
		    String sessionEmail = (String)session.getAttribute("findIdEmail");
		    String recoveryPurpose = (String)session.getAttribute("recoveryPurpose");
		    if(sessionId == null || !email.equals(sessionEmail) || !purpose.equals(recoveryPurpose)){
		        return 0;
		    }
		}
		String sendTimeKey = "emailSendTime_" + email.trim().toLowerCase(java.util.Locale.ROOT);
		Long emailSendTime = (Long)session.getAttribute(sendTimeKey);
	    if(emailSendTime != null && System.currentTimeMillis() - emailSendTime < EMAIL_SEND_INTERVAL) {
	        return -1;
	    }
	    long now = System.currentTimeMillis();
		@SuppressWarnings("unchecked")
		List<Long> emailSendHistory =
		         (List<Long>)session.getAttribute("emailSendHistory");
		if(emailSendHistory == null){
		     emailSendHistory = new ArrayList<>();
		}
		emailSendHistory.removeIf(time -> now - time >= EMAIL_SEND_LIMIT_TIME);
		if(emailSendHistory.size() >= EMAIL_SEND_MAX_COUNT){
		     return -2;
		}
		MimeMessage mimeMessage = mailSender.createMimeMessage();
		String random = "";
		for(int i = 0; i < 6; i++) {
		    random += secureRandom.nextInt(10);
		}

		String body = "<div style='background-color:#f3f7f5; padding:40px 15px; "
		            + "font-family:Arial, sans-serif;'>";

		body += "<div style='max-width:560px; margin:0 auto; "
		      + "background-color:white; border:1px solid #dce8e1; "
		      + "border-radius:16px; overflow:hidden;'>";

		body += "<div style='text-align:center; padding:30px 20px; "
		      + "border-bottom:4px solid #198754;'>";

		body += "<h1 style='color:#198754; font-size:36px; margin:0;'>"
		      + "&#9889;EVI-ON</h1>";

		body += "<p style='color:#73857a; font-size:13px; margin:8px 0 0;'>"
		      + "전기차 충전의 새로운 시작</p>";

		body += "</div>";

		body += "<div style='padding:35px 25px; text-align:center;'>";

		body += "<h2 style='color:#20372a; margin-top:0;'>"
		      + "이메일 인증 안내</h2>";

		body += "<p style='color:#47564d; font-size:15px; line-height:1.8;'>"
		      + "안녕하세요. <b>EVI-ON</b>입니다.<br>"
		      + "본인 확인을 위한 이메일 인증번호를 안내드립니다.<br>"
		      + "아래 인증번호를 인증번호 입력란에 입력해주세요."
		      + "</p>";

		body += "<div style='background-color:#eff8f2; "
		      + "border:1px solid #c6e5d1; border-radius:12px; "
		      + "padding:25px 15px; margin:25px 0;'>";

		body += "<p style='color:#198754; font-size:14px; "
		      + "font-weight:bold; margin:0 0 12px;'>"
		      + "이메일 인증번호</p>";

		body += "<span style='color:#198754; font-size:36px; "
		      + "font-weight:bold; letter-spacing:10px;'>"
		      + random + "</span>";

		body += "</div>";

		body += "<p style='color:#dc5959; font-size:14px; font-weight:bold;'>"
		      + "인증번호 유효시간은 발송 후 5분입니다."
		      + "</p>";

		body += "<p style='color:#849087; font-size:12px; "
		      + "line-height:1.8; margin-top:25px;'>"
		      + "본인이 요청하지 않은 인증 메일이라면<br>"
		      + "해당 메일을 무시하셔도 됩니다.</p>";

		body += "</div>";

		body += "<div style='background-color:#f8faf9; padding:20px; "
		      + "text-align:center; border-top:1px solid #dce8e1;'>";

		body += "<b style='color:#198754; font-size:16px;'>EVI-ON</b>";

		body += "<p style='color:#89958d; font-size:12px; line-height:1.8;'>"
		      + "본 메일은 발신 전용 메일입니다.<br>"
		      + "Copyright &copy; EVI-ON. All rights reserved.</p>";

		body += "</div></div></div>";
		
		MimeMessageHelper mimeMessageHepler = new MimeMessageHelper(mimeMessage);
		try {
			mimeMessageHepler.setFrom(mailUsername, "EVI-ON");
			mimeMessageHepler.setTo(email);
			mimeMessageHepler.setSubject("[EVi-on] 이메일 인증번호 안내");
			mimeMessageHepler.setText(body, true);
			mailSender.send(mimeMessage);
		} catch (MessagingException | UnsupportedEncodingException | MailException e) {
			e.printStackTrace();
			return 0;
		} 
		long sentTime = System.currentTimeMillis();
		session.setAttribute(sendTimeKey, sentTime);
		emailSendHistory.add(sentTime);
		session.setAttribute("emailSendHistory", emailSendHistory);
		session.removeAttribute("verifiedEmail");
		session.removeAttribute("verifiedEmailTime");
		session.removeAttribute("verifiedEmailPurpose");
		session.removeAttribute("verifiedEmailId");

		session.setAttribute("emailAuthCode", random);
		session.setAttribute("emailAuthAddress", email);
		session.setAttribute("emailAuthTime", System.currentTimeMillis() + 300000);
		session.setAttribute("emailAuthPurpose", purpose);
		session.setAttribute("emailAuthFailCount", 0);
		
		if("FIND_PWD".equals(purpose) || "FIND_ID".equals(purpose)){
		    session.setAttribute("emailAuthId", session.getAttribute("id"));
		} else {
		    session.removeAttribute("emailAuthId");
		}
		return 1;
	}
	
	@PostMapping("emailConfirm")
	public int checkEmailVerifyNum(@RequestParam("verifyNum") String verifyNum, @RequestParam("purpose") String purpose, HttpSession session) {
	    String emailAuthCode = (String)session.getAttribute("emailAuthCode");
	    Long emailAuthTime = (Long)session.getAttribute("emailAuthTime");
	    String emailAuthPurpose = (String)session.getAttribute("emailAuthPurpose");
	    if(emailAuthCode == null || emailAuthTime == null){
	        return -2;
	    }
	    if(System.currentTimeMillis() >= emailAuthTime){
	        clearEmailAuthCode(session);
	        return -2;
	    }
	    if(!purpose.equals(emailAuthPurpose)){
	        return 0;
	    }
	    if("FIND_PWD".equals(purpose) || "FIND_ID".equals(purpose)){
	        String emailAuthId = (String)session.getAttribute("emailAuthId");
	        String id = (String)session.getAttribute("id");
	        if(emailAuthId == null || !emailAuthId.equals(id)){
	            return 0;
	        }
	    }
	    if(emailAuthCode.equals(verifyNum)){
	        session.setAttribute("verifiedEmail", session.getAttribute("emailAuthAddress"));
	        session.setAttribute("verifiedEmailTime", System.currentTimeMillis() + 300000);
	        session.setAttribute("verifiedEmailPurpose", emailAuthPurpose);
	        session.setAttribute("verifiedEmailId", session.getAttribute("emailAuthId"));
	        clearEmailAuthCode(session);
	        return 1;
	    }
	    Integer failCount = (Integer)session.getAttribute("emailAuthFailCount");
	    if(failCount == null){
	        failCount = 0;
	    }
	    failCount++;
	    if(failCount >= EMAIL_AUTH_MAX_FAIL){
	        clearEmailAuthCode(session);
	        return -1;
	    }
	    session.setAttribute("emailAuthFailCount", failCount);
	    return 0;
	}
	
	private void clearEmailAuthCode(HttpSession session){
	    session.removeAttribute("emailAuthCode");
	    session.removeAttribute("emailAuthTime");
	    session.removeAttribute("emailAuthAddress");
	    session.removeAttribute("emailAuthPurpose");
	    session.removeAttribute("emailAuthId");
	    session.removeAttribute("emailAuthFailCount");
	}
	
	@PostMapping("findId")
	public boolean findId(@RequestParam HashMap<String, String> map, HttpSession session) {
	    String id = mService.findId(map);
	    String email = map.get("email");
	    String sessionId = (String)session.getAttribute("id");
	    String sessionEmail = (String)session.getAttribute("findIdEmail");
	    String recoveryPurpose = (String)session.getAttribute("recoveryPurpose");
	    if(id == null || email == null || !id.equals(sessionId)
	            || !email.equals(sessionEmail) || !"FIND_ID".equals(recoveryPurpose)){
	        clearEmailAuth(session);
	    }
	    if(id != null && email != null){
	        session.setAttribute("id", id);
	        session.setAttribute("findIdEmail", email);
	        session.setAttribute("recoveryPurpose", "FIND_ID");
	        return true;
	    }
	    return false;
	}
	
	@PostMapping("findPwd")
	public boolean findPwd(@RequestParam HashMap<String, String> map, HttpSession session) {
	    String id = map.get("id");
	    String email = map.get("email");
	    String sessionId = (String)session.getAttribute("id");
	    String sessionEmail = (String)session.getAttribute("findIdEmail");
	    String recoveryPurpose = (String)session.getAttribute("recoveryPurpose");
	    if(id == null || email == null || !id.equals(sessionId)
	            || !email.equals(sessionEmail) || !"FIND_PWD".equals(recoveryPurpose)){
	        clearEmailAuth(session);
	    }
	    int result = mService.findPwd(map);
	    if(result > 0){
	        session.setAttribute("id", id);
	        session.setAttribute("findIdEmail", email);
	        session.setAttribute("recoveryPurpose", "FIND_PWD");
	        return true;
	    }
	    clearEmailAuth(session);
	    return false;
	}
	
	private void clearEmailAuth(HttpSession session){
	    session.removeAttribute("id");
	    session.removeAttribute("findIdEmail");
	    session.removeAttribute("recoveryPurpose");

	    session.removeAttribute("verifiedEmail");
	    session.removeAttribute("verifiedEmailTime");
	    session.removeAttribute("verifiedEmailPurpose");
	    session.removeAttribute("verifiedEmailId");

	    clearEmailAuthCode(session);
	}
	
	@PatchMapping("resetPwd")
	public int resetPwd(@RequestParam("pwd") String pwd, @RequestParam("pwdConfirm") String pwdConfirm, HttpSession session) {
	    String id = (String)session.getAttribute("id");
	    String findIdEmail = (String)session.getAttribute("findIdEmail");
	    String verifiedEmail = (String)session.getAttribute("verifiedEmail");
	    Long verifiedEmailTime = (Long)session.getAttribute("verifiedEmailTime");
	    String verifiedEmailPurpose = (String)session.getAttribute("verifiedEmailPurpose");
	    String verifiedEmailId = (String)session.getAttribute("verifiedEmailId");

	    if(!"FIND_PWD".equals(verifiedEmailPurpose) && !"FIND_ID".equals(verifiedEmailPurpose)){
	        return 0;
	    }

	    if(verifiedEmailId == null || !verifiedEmailId.equals(id)){
	        return 0;
	    }

	    if(id == null || findIdEmail == null || verifiedEmail == null || verifiedEmailTime == null) {
	        return 0;
	    }

	    if(!findIdEmail.equals(verifiedEmail)) {
	        return 0;
	    }

	    if(System.currentTimeMillis() >= verifiedEmailTime) {
	        return 0;
	    }

	    if(!pwd.matches("^(?=.*[a-zA-Z])(?=.*[0-9])[!-~]{8,72}$")) {
	        return 0;
	    }

	    if(!pwd.equals(pwdConfirm)) {
	        return 0;
	    }
	    HashMap<String, String> map = new HashMap<>();
	    map.put("id", id);
	    Member m = mService.login(map);
	    if(m == null){
	        return 0;
	    }
	    if(bcrypt.matches(pwd, m.getPwd())){
	        return -1;
	    }
	    map.put("email", verifiedEmail);
	    map.put("pwd", bcrypt.encode(pwd));
	    int result = mService.resetPwd(map);
	    if(result > 0) {
	    	clearEmailAuth(session);
	    }
	    return result;
	}
	
	@PostMapping("login")
	public int login(@RequestParam HashMap<String, String> map, HttpSession session, HttpServletRequest request) {
	    Member loginUser = mService.login(map);
	    if(loginUser != null && bcrypt.matches(map.get("pwd"), loginUser.getPwd())){
	        clearEmailAuth(session);
	        loginUser.setPwd(null);
	        request.changeSessionId();
	        session.setAttribute("loginUser", loginUser);
	        return 1;
	    }
	    return 0;
	}
	
	@PostMapping("checkPwd")
	public int checkPwd(@RequestParam("pwd") String pwd, HttpSession session) {
		Member m = (Member)session.getAttribute("loginUser");
		HashMap<String, String> map = new HashMap<>();
		map.put("id", m.getId());
		Member login = mService.login(map);
		if(m != null && bcrypt.matches(pwd, login.getPwd())) {
			return 1;
		}
		return 0;
	}
	
	@PostMapping("checkSamePwd")
	public boolean checkSamePwd(@RequestParam("pwd") String pwd, HttpSession session) {
		String id = (String)session.getAttribute("id");
		HashMap<String, String> map = new HashMap<>();
		map.put("id", id);
		Member m = mService.login(map);
		if(m != null && bcrypt.matches(pwd, m.getPwd())) {
			return true;
		}
		return false;
	}
	
	@PostMapping("FavoriteStation")
	public int FavoriteStation(@RequestParam("statId") String statId, HttpSession session) {
	    Member loginUser = (Member)session.getAttribute("loginUser");
	    if(loginUser == null) {
	        return -2;
	    }
	    HashMap<String, String> map = new HashMap<>();
	    map.put("id", loginUser.getId());
	    map.put("statId", statId);

	    return mService.FavoriteStation(map);
	}
	
//	@GetMapping("checkFavorite")
//	public int checkFavorite(@RequestParam("statId") String statId, HttpSession session) {
//	    Member loginUser = (Member)session.getAttribute("loginUser");
//	    if(loginUser == null) {
//	        return -2;
//	    }
//	    HashMap<String, String> map = new HashMap<>();
//	    map.put("id", loginUser.getId());
//	    map.put("statId", statId);
//	    return mService.checkFavorite(map);
//	}
	
	@PostMapping("/deleteFavorite")
	public int deleteFavorite(@RequestParam("statId") String statId, HttpSession session) {
	    Member loginUser = (Member)session.getAttribute("loginUser");
	    if(loginUser == null) {
	        return -2;
	    }
	    HashMap<String, String> map = new HashMap<>();
	    map.put("id", loginUser.getId());
	    map.put("statId", statId);
	    return mService.deleteFavorite(map);
	}
	
	@GetMapping("/favorites")
	public List<Station> favorites(HttpSession session, HttpServletResponse response) {
	    Member loginUser = (Member)session.getAttribute("loginUser");
	    if(loginUser == null) {
	    	response.setStatus(401);
	        return Collections.emptyList();
	    }
	    return mService.selectFavorites(loginUser.getId());
	}
}
