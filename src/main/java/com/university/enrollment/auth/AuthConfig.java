package com.university.enrollment.auth;

import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
class AuthConfig implements WebMvcConfigurer {

    private final RequestUserResolver requestUserResolver;

    AuthConfig(RequestUserResolver requestUserResolver) {
        this.requestUserResolver = requestUserResolver;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(requestUserResolver);
    }
}
