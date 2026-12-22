package com.atelier.community;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class CommunityWebConfig implements WebMvcConfigurer {
    @Value("${atelier.frontend-origins:}")
    private String[] origins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        if (origins.length == 0) return;
        for (String path : List.of("/demo/session", "/contests/**", "/studios/**", "/exhibitions/**", "/home/**", "/posts/**", "/notices/**", "/faqs/**",
                "/login", "/logout", "/restore", "/me", "/register", "/nicknames/**", "/verifications/**",
                "/password-resets", "/password-resets/**", "/members/**")) {
            registry.addMapping(path).allowedOrigins(origins).allowCredentials(true)
                    .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
        }
    }
}
