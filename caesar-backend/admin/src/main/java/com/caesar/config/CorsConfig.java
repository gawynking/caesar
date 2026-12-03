package com.caesar.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import com.caesar.security.SuperAdminInterceptor;
import javax.annotation.Resource;

@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Resource private SuperAdminInterceptor superAdminInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(superAdminInterceptor).addPathPatterns("/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") // 所有接口
                .allowCredentials(true) // 是否发送 Cookie
                .allowedOriginPatterns("*") // 支持域
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS") // 支持业务请求及跨域预检
                .allowedHeaders("*")
                .exposedHeaders("*");
    }
}
