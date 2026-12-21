package kh.evion.berry.controller;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;

import kh.evion.berry.model.BerryData;
import kh.evion.member.model.service.MemberService;
import kh.evion.member.model.vo.Member;

@Controller
public class BerryController {

    private final MemberService memberService;
    private BerryData latestData;
    private Instant receivedAt;

    public BerryController(MemberService memberService) {
        this.memberService = memberService;
    }

    // 화면과 데이터 조회 모두 서버에서 관리자 권한을 확인
    @GetMapping("/berry")
    public String berry(HttpSession session, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        if (session.getAttribute("loginUser") == null) {
            return "redirect:/member/login";
        }
        checkAdmin(session);
        return "views/berry/berry";
    }

    // 라즈베리파이 기존 데이터 수신 방식은 유지 (관리자 조회와 별도)
    @PostMapping("/berry/data")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public synchronized void receive(@RequestBody BerryData data) {
        if (data == null || !data.valid()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid data");
        }
        latestData = data;
        receivedAt = Instant.now();
    }

    @GetMapping("/berry/data")
    @ResponseBody
    public synchronized Map<String, Object> getData(HttpSession session, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        checkAdmin(session);
        if (latestData == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No data");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("online", latestData.online);
        result.put("visitors", latestData.visitors);
        result.put("views", latestData.views);
        result.put("hourly", latestData.hourly);
        result.put("pageViews", latestData.pageViews);
        result.put("receivedAt", receivedAt.toString());
        boolean connected = Instant.now().isBefore(receivedAt.plusSeconds(15));
        result.put("connected", connected);
        return result;
    }

    private void checkAdmin(HttpSession session) {
        Member user = (Member) session.getAttribute("loginUser");
        if (user == null || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!"Y".equals(user.getIsAdmin())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        // 기존 MemberService.login은 ID로 활성 회원을 조회하는 메서드이다.
        // 현재 DB 권한을 재확인하여 로그인 후 관리자 권한이 회수된 경우도 차단한다.
        HashMap<String, String> params = new HashMap<>();
        params.put("id", user.getId());
        Member current = memberService.login(params);
        if (current == null) {
            session.invalidate();
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!"Y".equals(current.getIsAdmin())) {
            session.invalidate();
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }
}
