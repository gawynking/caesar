package com.caesar.security;

import com.caesar.entity.CaesarUser;
import com.caesar.service.LoginService;
import com.caesar.service.UserManagerService;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.annotation.Resource;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class AuthenticationFilter extends OncePerRequestFilter {
    @Resource private AuthTokenService tokenService;
    @Resource private LoginService loginService;
    @Resource private UserManagerService userService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return "OPTIONS".equalsIgnoreCase(request.getMethod()) || path.equals("/auth/login") || path.equals("/auth/register") || path.equals("/auth/getTeamList");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        String token = authorization != null && authorization.startsWith("Bearer ") ? authorization.substring(7) : null;
        String username = tokenService.verify(token);
        CaesarUser user = username == null ? null : loginService.findByUsername(username);
        if (user == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "登录状态无效或已过期");
            return;
        }
        boolean superAdmin = "admin".equals(user.getUsername()) && Boolean.TRUE.equals(userService.validAdminUser("admin"));
        CurrentUser.set(new CurrentUser.Identity(user.getId(), user.getUsername(), superAdmin));
        try {
            chain.doFilter(request, response);
        } finally {
            CurrentUser.clear();
        }
    }
}
