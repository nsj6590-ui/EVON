package kh.evion.common.config;

import java.io.File;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import kh.evion.common.interceptor.CheckLoginInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${file.upload.path}")
    private String uploadPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/profile/**")
                .addResourceLocations(new File(uploadPath, "profile").toURI().toString() + 
                        (new File(uploadPath, "profile").toURI().toString().endsWith("/") ? "" : "/"));
    }
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new CheckLoginInterceptor())
                .addPathPatterns("/member/**")
                .excludePathPatterns("/member/login", "/member/enroll", "/member/checkValue", "/member/email",
                					 "/member/emailConfirm", "/member/findId", "/member/findIdResult", "/member/findPwd",
                					 "/member/findPwdResult","/member/resetPwd");
    }
}