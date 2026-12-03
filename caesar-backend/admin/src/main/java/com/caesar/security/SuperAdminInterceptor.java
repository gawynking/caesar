package com.caesar.security;

import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
public class SuperAdminInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod)) return true;
        HandlerMethod method = (HandlerMethod) handler;
        boolean required = method.hasMethodAnnotation(RequireSuperAdmin.class)
                || method.getBeanType().isAnnotationPresent(RequireSuperAdmin.class);
        if (!required) return true;
        CurrentUser.Identity identity = CurrentUser.get();
        if (identity != null && identity.isSuperAdmin()) return true;
        response.sendError(HttpServletResponse.SC_FORBIDDEN, "需要超级管理员权限");
        return false;
    }
}
