package com.interview.customer;

import com.interview.platform.common.security.JwtTokenService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Duration;

@SpringBootApplication
public class CustomerServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    @Bean
    JwtTokenService jwtTokenService(@Value("${spring.security.jwt.secret:replace-this-with-a-very-long-512-bit-secret-for-interview-reference-project}") String secret,
                                    @Value("${spring.security.jwt.access-token-ttl-minutes:120}") long ttlMinutes) {
        return new JwtTokenService(secret, Duration.ofMinutes(ttlMinutes));
    }
}
