package kh.evion.common.interceptor;

import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import kh.evion.member.model.service.MemberService;
import kh.evion.member.model.vo.Member;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CheckLoginInterceptor implements HandlerInterceptor {
	
	private final MemberService mService;

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
		response.setHeader("Cache-Control", "no-store");
	    HttpSession session = request.getSession(false);
	    Member loginUser = session == null ? null : (Member)session.getAttribute("loginUser");
	    String url = request.getRequestURI();
	    boolean isFavoriteRequest = url.equals("/member/FavoriteStation")
	                             || url.equals("/member/deleteFavorite")
	                             || url.equals("/member/favorites");
	    if(loginUser == null){
	        String msg = "로그인 후 이용해주세요.";
	        response.setContentType("text/html; charset=UTF-8");
	        response.getWriter().write("<script>alert('" + msg + "'); location.href='/member/login';</script>");
	        response.getWriter().flush();
	        return false;
	    }
	    if(!"Y".equals(mService.checkMemberStatus(loginUser.getId()))) {
	        session.invalidate();
	        if(isFavoriteRequest){
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return false;
            }
	        response.setContentType("text/html; charset=UTF-8");
	        response.getWriter().write("<script>alert('이용할 수 없는 계정입니다.'); location.href='/member/login';</script>");
	        response.getWriter().flush();
	        return false;
	    }
	    return true;
	}
}