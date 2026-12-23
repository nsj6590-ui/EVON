package kh.evion.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import kh.evion.common.interceptor.CheckGuestInterceptor;
import kh.evion.common.interceptor.CheckLoginInterceptor;
import kh.evion.member.model.service.MemberService;
import lombok.RequiredArgsConstructor;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
	
	private final MemberService mService;
	
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new CheckLoginInterceptor(mService))
                .addPathPatterns("/member/**")
                .excludePathPatterns("/member/login", "/member/enroll", "/member/checkValue", "/member/email",
                					 "/member/emailConfirm", "/member/findId", "/member/findIdResult", "/member/findPwd",
                					 "/member/findPwdResult","/member/resetPwd", "/member/checkSamePwd");
        
        registry.addInterceptor(new CheckGuestInterceptor())
        .addPathPatterns("/member/login", "/member/enroll", "/member/findId", 
        				 "/member/findIdResult", "/member/findPwd", "/member/findPwdResult");
    }
}