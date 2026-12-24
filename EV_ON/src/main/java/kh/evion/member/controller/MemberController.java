package kh.evion.member.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import jakarta.servlet.http.HttpSession;
import kh.evion.charge.model.vo.Station;
import kh.evion.member.model.service.MemberService;
import kh.evion.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
@RequestMapping("/member")
public class MemberController {
	
	private final MemberService mService;
	private final BCryptPasswordEncoder bcrypt;
	private final Cloudinary cloudinary;
	private static final String ID_REGEX = "^(?=.*[a-zA-Z])[a-zA-Z0-9]{8,20}$";
	private static final String PWD_REGEX = "^(?=.*[a-zA-Z])(?=.*[0-9])[!-~]{8,72}$";
	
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
		
		if(m.getId() == null || !m.getId().matches(ID_REGEX)){
		    ra.addFlashAttribute("msg", "아이디는 영문 또는 영문과 숫자 조합으로 8~20자 입력해 주세요.");
		    return "redirect:/member/enroll";
		}
		
		if(m.getPwd() == null || !m.getPwd().matches(PWD_REGEX)){
		    ra.addFlashAttribute("msg", "비밀번호는 영문과 숫자를 포함하여 8자 이상 입력해 주세요.");
		    return "redirect:/member/enroll";
		}
		
		m.setPwd(bcrypt.encode(m.getPwd()));
		
		String verifiedEmail = (String)session.getAttribute("verifiedEmail");
		Long verifiedEmailTime = (Long)session.getAttribute("verifiedEmailTime");
		String verifiedEmailPurpose = (String)session.getAttribute("verifiedEmailPurpose");
		
		if(verifiedEmail == null || !verifiedEmail.equals(m.getEmail())|| verifiedEmailTime == null || System.currentTimeMillis() >= verifiedEmailTime || !"ENROLL".equals(verifiedEmailPurpose)) {
			ra.addFlashAttribute("msg", "이메일 인증을 진행해주세요");
			return "redirect:/member/enroll";
		}
		
		int result = mService.insertMember(m);
		if(result > 0) {
			session.removeAttribute("verifiedEmail");
		    session.removeAttribute("verifiedEmailTime");
		    session.removeAttribute("verifiedEmailPurpose");
		    session.removeAttribute("verifiedEmailId");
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
	public String findIdResult(HttpSession session, Model model){
	    String id = (String)session.getAttribute("id");
	    String findIdEmail = (String)session.getAttribute("findIdEmail");
	    String verifiedEmail = (String)session.getAttribute("verifiedEmail");
	    Long verifiedEmailTime = (Long)session.getAttribute("verifiedEmailTime");
	    String verifiedEmailPurpose = (String)session.getAttribute("verifiedEmailPurpose");
	    String verifiedEmailId = (String)session.getAttribute("verifiedEmailId");
	    if(id == null || findIdEmail == null || !findIdEmail.equals(verifiedEmail)
	            || verifiedEmailTime == null || System.currentTimeMillis() >= verifiedEmailTime
	            || !"FIND_ID".equals(verifiedEmailPurpose)
	            || !id.equals(verifiedEmailId)){
	        return "redirect:/member/findId";
	    }
	    model.addAttribute("id", id);
	    return "views/member/findIdResult";
	}
	
	@GetMapping("findPwdResult")
	public String findPwdResult(HttpSession session){
	    String id = (String)session.getAttribute("id");
	    String findIdEmail = (String)session.getAttribute("findIdEmail");
	    String verifiedEmail = (String)session.getAttribute("verifiedEmail");
	    Long verifiedEmailTime = (Long)session.getAttribute("verifiedEmailTime");
	    String verifiedEmailPurpose = (String)session.getAttribute("verifiedEmailPurpose");
	    String verifiedEmailId = (String)session.getAttribute("verifiedEmailId");
	    if(id == null || findIdEmail == null || verifiedEmail == null || verifiedEmailTime == null || !findIdEmail.equals(verifiedEmail)
	            || System.currentTimeMillis() >= verifiedEmailTime || (!"FIND_PWD".equals(verifiedEmailPurpose) && !"FIND_ID".equals(verifiedEmailPurpose)) || !id.equals(verifiedEmailId)){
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
	public String myPage(HttpSession session, Model model) {
		Member loginUser = (Member)session.getAttribute("loginUser");
	    List<Station> favorites = mService.selectFavorites(loginUser.getId());
	    model.addAttribute("favorites", favorites);
	    return "views/member/myPage";
	}
	
	@GetMapping("editMember")
	public String editMember() {
		return "views/member/editMember";
	}
	
	@PostMapping("updateProfile")
	public String updateProfile(@RequestParam("profileFile") MultipartFile file, HttpSession session, RedirectAttributes ra) {
	    Member m = (Member)session.getAttribute("loginUser");
	    if(m == null){
	        return "redirect:/member/login";
	    }
	    if(file.isEmpty()){
	        ra.addFlashAttribute("msg", "이미지를 선택해주세요.");
	        return "redirect:/member/myPage";
	    }
	    if(file.getSize() > 1024 * 1024){
	        ra.addFlashAttribute("msg", "이미지 용량은 1MB 이하로 등록해주세요.");
	        return "redirect:/member/myPage";
	    }
	    String oldProfile = m.getProfile();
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
	    String publicId;
	    try{
	        Map<?, ?> uploadResult = cloudinary.uploader().upload(
	            file.getBytes(),
	            ObjectUtils.asMap(
	                "resource_type", "image",
	                "allowed_formats", new String[]{"jpg", "jpeg", "png", "webp"},
	                "public_id", "evion/profile/" + UUID.randomUUID(),
	                "overwrite", false
	            )
	        );
	        publicId = (String)uploadResult.get("public_id");
	    }catch(IOException | RuntimeException e){
	        e.printStackTrace();
	        ra.addFlashAttribute("msg", "이미지 저장에 실패했습니다.");
	        return "redirect:/member/myPage";
	    }

	    Member updateMember = new Member();
	    updateMember.setId(m.getId());
	    updateMember.setProfile(publicId);
	    int result;
	    try{
	        result = mService.updateProfile(updateMember);
	    }catch(RuntimeException e){
	        e.printStackTrace();
	        result = 0;
	    }
	    if(result > 0){
	        deleteCloudinaryImage(oldProfile);
	        m.setProfile(publicId);
	        session.setAttribute("loginUser", m);
	        ra.addFlashAttribute("msg", "프로필 이미지가 변경되었습니다.");
	    }else{
	        deleteCloudinaryImage(publicId);
	        ra.addFlashAttribute("msg", "프로필 이미지 변경에 실패했습니다.");
	    }
	    return "redirect:/member/myPage";
	}
	
	private void deleteCloudinaryImage(String publicId) {
	    if(publicId != null && publicId.startsWith("evion/profile/")){
	        try{
	            Map<?, ?> result = cloudinary.uploader().destroy(
	                publicId,
	                ObjectUtils.asMap(
	                    "resource_type", "image",
	                    "invalidate", true
	                )
	            );
	            if(!"ok".equals(result.get("result")) &&
	               !"not found".equals(result.get("result"))){
	                System.err.println("Cloudinary 이미지 삭제 실패");
	            }
	        }catch(IOException | RuntimeException e){
	            e.printStackTrace();
	        }
	    }
	}
	
	@PostMapping("deleteProfile")
	public String deleteProfileImage(HttpSession session, RedirectAttributes ra) {
	    Member m = (Member)session.getAttribute("loginUser");
	    if(m == null){
	        return "redirect:/member/login";
	    }
	    String oldProfile = m.getProfile();
	    if(oldProfile == null){
	        return "redirect:/member/myPage";
	    }
	    Member updateMember = new Member();
	    updateMember.setId(m.getId());
	    updateMember.setProfile(null);
	    int result = mService.updateProfile(updateMember);
	    if(result > 0){
	        deleteCloudinaryImage(oldProfile);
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
		Long verifiedEmailTime = (Long)session.getAttribute("verifiedEmailTime");
		String verifiedEmailPurpose = (String)session.getAttribute("verifiedEmailPurpose");
		Member loginUser = (Member)session.getAttribute("loginUser");
		if(m.getEmail() == null || m.getEmail().isBlank()){
		    return "redirect:/member/editMember";
		}
		if(!loginUser.getEmail().equals(m.getEmail())){
		    if(!m.getEmail().equals(verifiedEmail) || verifiedEmailTime == null || System.currentTimeMillis() >= verifiedEmailTime || !"EDIT_MEMBER".equals(verifiedEmailPurpose)){
		        ra.addFlashAttribute("msg", "이메일 인증을 다시 진행해주세요.");
		        return "redirect:/member/editMember";
		    }
		}
		m.setId(loginUser.getId());
		int result = mService.updateMember(m);
		if(result > 0) {
			HashMap<String, String> map = new HashMap<>();
			map.put("id", m.getId());
			Member login = mService.login(map);
			login.setPwd(null);
			session.setAttribute("loginUser", login);
			session.removeAttribute("verifiedEmail");
			session.removeAttribute("verifiedEmailTime");
			session.removeAttribute("verifiedEmailPurpose");
			session.removeAttribute("verifiedEmailId");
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
	    if(m != null){
	        if(!bcrypt.matches(pwd, m.getPwd())){
	            ra.addFlashAttribute("msg", "현재 비밀번호가 일치하지 않습니다.");
	            return "redirect:/member/myPage";
	        }
	        int result = mService.deleteMember(loginUser.getId());
	        if(result > 0){
	        	session.invalidate();
	            deleteCloudinaryImage(m.getProfile());
	            return "views/member/withdrawComplete";
	        }
	    }
	    ra.addFlashAttribute("msg", "회원 탈퇴에 실패했습니다. 잠시 후 다시 시도해 주세요.");
	    return "redirect:/member/myPage";
	}
	
	@PostMapping("updatePassword")
	public String updatePassword(@RequestParam HashMap<String, String> map, HttpSession session, RedirectAttributes ra) {
		Member m = (Member)session.getAttribute("loginUser");
		if(map.get("newPwd") == null || !map.get("newPwd").matches(PWD_REGEX)){
		    ra.addFlashAttribute("msg", "비밀번호는 영문과 숫자를 포함하여 8자 이상 입력해 주세요.");
		    return "redirect:/member/myPage";
		}
		String id = m.getId();
		map.put("id", id);
		Member login = mService.login(map);
		if(m != null && bcrypt.matches(map.get("currentPwd"), login.getPwd())) {
			if(bcrypt.matches(map.get("newPwd"), login.getPwd())){
			    ra.addFlashAttribute("msg", "기존 비밀번호와 다른 비밀번호를 입력해 주세요.");
			    return "redirect:/member/myPage";
			}
			map.put("newPwd", bcrypt.encode(map.get("newPwd")));
			int result = mService.udpatePassword(map);
			if(result > 0) {
				session.invalidate();
				ra.addFlashAttribute("msg", "비밀번호가 정상적으로 변경되었습니다. 새 비밀번호로 다시 로그인해 주세요.");
				return "redirect:/member/login";
			}
		}
		ra.addFlashAttribute("msg", "비밀번호 변경에 실패했습니다. 잠시 후 다시 시도해 주세요.");
		return "redirect:/";
	}
}
