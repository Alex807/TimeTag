package com.alexburada.TimeTag.phoneverification.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Provides the BCrypt encoder used to hash SMS verification codes.
 */
@Configuration
public class PhoneVerificationConfig {

    @Bean
    public PasswordEncoder phoneCodePasswordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
