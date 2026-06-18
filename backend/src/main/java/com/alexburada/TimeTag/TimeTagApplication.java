package com.alexburada.TimeTag;

import com.alexburada.TimeTag.security.GoogleProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(GoogleProperties.class)
public class TimeTagApplication {

	public static void main(String[] args) {
		SpringApplication.run(TimeTagApplication.class, args);
	}

}
