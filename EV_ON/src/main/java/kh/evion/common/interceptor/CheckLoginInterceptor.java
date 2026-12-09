package kh.evion.common.interceptor;

import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.support.RequestContextUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import kh.evion.member.model.vo.Member;

public class CheckLoginInterceptor implements HandlerInterceptor {

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
	    HttpSession session = request.getSession();
	    Member loginUser = (Member)session.getAttribute("loginUser");
	    System.out.println("Interceptor 실행 : " + request.getRequestURI());
	    System.out.println("로그인 여부 : " + (loginUser != null));
	    if(loginUser == null){
	        System.out.println("Interceptor 실행 : " + request.getRequestURI());
	        String msg = "로그인 후 이용해주세요.";
	        response.setContentType("text/html; charset=UTF-8");
	        response.getWriter().write("<script>alert('" + msg + "'); location.href='/member/login';</script>");
	        response.getWriter().flush();
	        return false;
	    }
	    return HandlerInterceptor.super.preHandle(request, response, handler);
	}
}