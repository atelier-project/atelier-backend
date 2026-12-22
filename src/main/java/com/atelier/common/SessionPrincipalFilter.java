package com.atelier.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.security.Principal;

/** 로그인 세션의 회원 ID를 Principal로 노출한다. 커뮤니티 API는 Principal로 회원을 식별한다. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class SessionPrincipalFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(LoginMember.SESSION_KEY) instanceof LoginMember member) {
            Principal principal = () -> Long.toString(member.id());
            request = new HttpServletRequestWrapper(request) {
                @Override
                public Principal getUserPrincipal() {
                    return principal;
                }
            };
        }
        chain.doFilter(request, response);
    }
}
