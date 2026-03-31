package com.interview.gateway;

import com.interview.platform.common.security.JwtTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Duration;

@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }

    @Bean
    JwtTokenService jwtTokenService(@Value("${spring.security.jwt.secret}") String secret,
                                    @Value("${spring.security.jwt.access-token-ttl-minutes:120}") long ttlMinutes) {
        return new JwtTokenService(secret, Duration.ofMinutes(ttlMinutes));
    }
}
