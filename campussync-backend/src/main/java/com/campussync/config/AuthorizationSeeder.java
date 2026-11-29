package com.campussync.config;

import com.campussync.service.AuthorizationSeedService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class AuthorizationSeeder {

    private final AuthorizationSeedService seedService;

    @Bean
    public ApplicationRunner authorizationRunner() {
        return args -> {
            seedService.seedAuthorizationData();
        };
    }
}
