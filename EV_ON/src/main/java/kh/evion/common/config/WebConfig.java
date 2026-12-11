package kh.evion.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import kh.evion.common.interceptor.CheckLoginInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new CheckLoginInterceptor())
                .addPathPatterns("/member/**")
                .excludePathPatterns("/member/login", "/member/enroll", "/member/checkValue", "/member/email",
                					 "/member/emailConfirm", "/member/findId", "/member/findIdResult", "/member/findPwd",
                					 "/member/findPwdResult","/member/resetPwd", "/member/checkSamePwd", "/member/checkFavorite", 
                					 "/member/FavoriteStation", "/member/favorites", "/member/deleteFavorite");
    }
}