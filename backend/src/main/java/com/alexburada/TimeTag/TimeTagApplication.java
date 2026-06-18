package com.alexburada.TimeTag;

import com.alexburada.TimeTag.security.GoogleProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

// Exclude the default in-memory user (and its generated-password warning): authentication is
// handled entirely by GoogleTokenAuthFilter, so the form-login/HTTP-Basic UserDetailsService is unused.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableConfigurationProperties(GoogleProperties.class)
public class TimeTagApplication {

	public static void main(String[] args) {
		SpringApplication.run(TimeTagApplication.class, args);
	}

}
