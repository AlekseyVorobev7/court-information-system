package com.example.court;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

@SpringBootApplication
public class CourtApplication {

	public static void main(String[] args) {
		SpringApplication.run(CourtApplication.class, args);
	}

}
