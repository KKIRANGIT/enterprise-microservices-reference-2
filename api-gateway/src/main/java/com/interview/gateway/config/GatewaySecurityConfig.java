package com.interview.gateway.config;

import com.interview.gateway.filter.JwtPropagationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.WebFilter;

@Configuration
public class GatewaySecurityConfig {

    @Bean
    @Order(-10)
    WebFilter jwtPropagationWebFilter(JwtPropagationFilter filter) {
        return filter;
    }

    @Bean
    public org.springframework.cloud.gateway.filter.ratelimit.KeyResolver userKeyResolver() {
        return exchange -> {
            ServerHttpRequest request = exchange.getRequest();
            String principal = request.getHeaders().getFirst("X-User-Email");
            if (principal == null || principal.isBlank()) {
                principal = request.getRemoteAddress() != null ? request.getRemoteAddress().toString() : "anonymous";
            }
            return reactor.core.publisher.Mono.just(principal);
        };
    }
}
