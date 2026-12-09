package kh.evion.member.controller;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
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
	
	@Value("${file.upload.path}")
	private String uploadPath;
	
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
	
	@GetMapping("myPage")
	public String myPage(HttpSession session) {
	    return "views/member/myPage";
	}
	
	@GetMapping("editMember")
	public String editMember(HttpSession session) {
		return "views/member/editMember";
	}
	
	@PostMapping("updateProfile")
	public String updateProfile(@RequestParam("profileFile") MultipartFile file, HttpSession session, RedirectAttributes ra) {
		 Member m = (Member)session.getAttribute("loginUser");

		 if(file.isEmpty()){
		        ra.addFlashAttribute("msg", "이미지를 선택해주세요.");
		        return "redirect:/member/myPage";
	    }

	    File folder = new File(uploadPath, "profile");

	    if(!folder.exists()){
	        folder.mkdirs();
	    }

	    String oldProfile = m.getProfile();

	    SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmssSSS");
	    int ranNum = (int)(Math.random()*100000);

	    String originFileName = file.getOriginalFilename();

	    if(originFileName == null || originFileName.lastIndexOf(".") == -1){
	        ra.addFlashAttribute("msg", "올바른 이미지 파일을 선택해주세요.");
	        return "redirect:/member/myPage";
	    }

	    String extension = originFileName.substring(originFileName.lastIndexOf(".")).toLowerCase();

	    if(!extension.equals(".jpg") && !extension.equals(".jpeg") && !extension.equals(".png") && !extension.equals(".webp")){
	        ra.addFlashAttribute("msg", "이미지 파일만 등록할 수 있습니다.");
	        return "redirect:/member/myPage";
	    }

	    String renameFileName = sdf.format(new Date()) + ranNum + extension;

	    File saveFile = new File(folder, renameFileName);
	    try{
	        file.transferTo(saveFile);
	    }catch(IllegalStateException | IOException e){
	        e.printStackTrace();
	        saveFile.delete();

	        ra.addFlashAttribute("msg", "이미지 저장에 실패했습니다.");
	        return "redirect:/member/myPage";
	    }
	    m.setProfile(renameFileName);
	    int result;
	    try{
	        result = mService.updateProfile(m);
	    }catch(RuntimeException e){
	        e.printStackTrace();
	        result = 0;
	    }
	    if(result > 0){
	    	if(oldProfile != null){
	            File f = new File(folder, oldProfile);
	            if(f.isFile() && !f.delete()){
	                System.err.println("기존 프로필 이미지 삭제 실패");
	            }
	        }
	        session.setAttribute("loginUser", m);
	        ra.addFlashAttribute("msg", "프로필 이미지가 변경되었습니다.");
	    }else{
	        saveFile.delete();
	        m.setProfile(oldProfile);
	        ra.addFlashAttribute("msg", "프로필 이미지 변경에 실패했습니다.");
	    }

	    return "redirect:/member/myPage";
	}
	
	@PostMapping("deleteProfile")
	public String deleteProfileImage(HttpSession session, RedirectAttributes ra) {

	    Member m = (Member)session.getAttribute("loginUser");

	    String oldProfile = m.getProfile();

	    if(oldProfile == null){
	        return "redirect:/member/myPage";
	    }

	    Member updateMember = new Member();
	    updateMember.setId(m.getId());
	    updateMember.setProfile(null);

	    int result = mService.updateProfile(updateMember);

	    if(result > 0){
	        File folder = new File(uploadPath, "profile");
	        if(oldProfile.matches("[a-zA-Z0-9-]+\\.(jpg|jpeg|png|webp)")){
	            File f = new File(folder, oldProfile);
	            f.delete();
	        }
	        m.setProfile(null);
	        session.setAttribute("loginUser", m);
	        ra.addFlashAttribute("msg", "기본 이미지로 변경되었습니다.");
	    }else{
	        ra.addFlashAttribute("msg", "프로필 이미지 변경에 실패했습니다.");
	    }
	    return "redirect:/member/myPage";
	}
	
	@PostMapping("updateMember")
	public String updateMember(@ModelAttribute Member m, HttpSession session, RedirectAttributes ra) {
		String verifiedEmail = (String)session.getAttribute("verifiedEmail");
		Member loginUser = (Member)session.getAttribute("loginUser");
		if(m.getEmail() == null || m.getEmail().isBlank()){
		    return "redirect:/member/editMember";
		}
		if(!loginUser.getEmail().equals(m.getEmail())){
		    if(!m.getEmail().equals(verifiedEmail)){
		        return "redirect:/member/editMember";
		    }
		}
		m.setId(loginUser.getId());
		int result = mService.updateMember(m);
		if(result > 0) {
			HashMap<String, String> map = new HashMap<>();
			map.put("id", m.getId());
			Member login = mService.login(map);
			session.setAttribute("loginUser", login);
			session.removeAttribute("verifiedEmail");
			ra.addFlashAttribute("msg", "회원정보가 정상적으로 수정되었습니다.");
			return "redirect:/member/myPage";
		}
		ra.addFlashAttribute("msg", "회원정보 수정에 실패했습니다. 다시 시도해주세요.");
		return "redirect:/member/editMember";
	}
	
	@PostMapping("withdraw")
	public String deleteMember(@RequestParam("pwd") String pwd, HttpSession session, RedirectAttributes ra) {
		Member loginUser = (Member)session.getAttribute("loginUser");
		HashMap<String, String> map = new HashMap<>();
		map.put("id", loginUser.getId());
		Member m = mService.login(map);
		if(loginUser != null && bcrypt.matches(pwd, m.getPwd())) {
			int result = mService.deleteMember(loginUser.getId());
			if(result > 0 ) {
				session.invalidate();
				return "views/member/withdrawComplete";
			}
		}
		ra.addFlashAttribute("msg", "회원 탈퇴에 실패했습니다. 잠시 후 다시 시도해 주세요.");
		return "redirect:/member/myPage";
	}
}
