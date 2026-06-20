package com.alexburada.TimeTag.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class TimeConfig {

    /**
     * The system clock, exposed as an injectable bean so time-dependent logic (e.g. "is this slot in
     * the past?") can be unit-tested with a fixed clock.
     */
    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }
}
