package com.atelier.community;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.security.Principal;
import java.util.Set;

import static org.springframework.http.HttpStatus.*;

@RestController
@Profile("local")
@ConditionalOnProperty(name = "atelier.demo.enabled", havingValue = "true")
@RequiredArgsConstructor
public class DemoSession extends OncePerRequestFilter {
    private static final String SESSION = DemoSession.class.getName();
    private static final String ID = "-11006";
    private static final Set<String> ROUTES = Set.of("posts", "studios", "contests", "home", "exhibitions", "notices");
    private final JdbcClient db;

    record Guest(String id, String name, String bio) {}

    @PostMapping("/demo/session")
    public Guest start(HttpServletRequest request) {
        var name = db.sql("""
                select nickname from member where id=-11006 and email='ssafy@demo.invalid'
                and role='USER' and deleted_at is null and password='!'
                """).query(String.class).optional().orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        request.getSession().setAttribute(SESSION, true);
        request.changeSessionId();
        return new Guest(ID, name, "Atelier 개발용 체험 계정");
    }

    @GetMapping("/demo/session")
    public Guest current(HttpServletRequest request) {
        if (!active(request)) throw new ResponseStatusException(UNAUTHORIZED);
        return new Guest(ID, "SSAFY", "Atelier 개발용 체험 계정");
    }

    @DeleteMapping("/demo/session")
    @ResponseStatus(NO_CONTENT)
    public void end(HttpServletRequest request) {
        if (active(request)) request.getSession().invalidate();
    }

    private boolean active(HttpServletRequest request) {
        return request.getSession(false) != null && Boolean.TRUE.equals(request.getSession().getAttribute(SESSION));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        String[] parts = request.getServletPath().split("/", 3);
        if (request.getUserPrincipal() == null && parts.length > 1 && ROUTES.contains(parts[1]) && active(request)) {
            request = new HttpServletRequestWrapper(request) {
                @Override public Principal getUserPrincipal() { return () -> ID; }
            };
        }
        chain.doFilter(request, response);
    }
}
