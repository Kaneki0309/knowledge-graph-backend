package com.knowledgegraph.config;

import com.knowledgegraph.interceptor.JwtInterceptor;
import com.knowledgegraph.util.JwtUtil;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final  JwtUtil jwtUtil;
    public WebConfig(JwtUtil jwtUtil){
        this.jwtUtil=jwtUtil;
    }
    @Override
    public void addInterceptors(InterceptorRegistry registry){
        registry.addInterceptor(new JwtInterceptor(jwtUtil))
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/api/auth/login",
                        "/api/auth/register",
                        "/api/ping",
                        "/swagger-ui.html",    // 新增 ↓ Swagger 页面
                        "/swagger-ui/**",      // 新增 ↓ Swagger 前端资源
                        "/v3/api-docs/**",     // 新增 ↓ OpenAPI JSON
                        "/swagger-resources/**", // 新增（保险）
                        "/webjars/**"          // 新增 ↓ 静态资源
                );
    }
}
