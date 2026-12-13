package com.example.namdapha_backend;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {"com.example.namdapha_backend"})

public class NamdaphaBackendApplication {

	public static void main(String[] args) {
		// Load .env file and set system properties
		Dotenv dotenv = Dotenv.configure()
				.ignoreIfMissing()
				.load();
		
		// Set environment variables for Spring Boot to use
		if (dotenv.get("PORT") != null) {
			System.setProperty("PORT", dotenv.get("PORT"));
		}
		if (dotenv.get("MONGODB_URI") != null) {
			System.setProperty("MONGODB_URI", dotenv.get("MONGODB_URI"));
		}
		if (dotenv.get("MONGODB_DATABASE") != null) {
			System.setProperty("MONGODB_DATABASE", dotenv.get("MONGODB_DATABASE"));
		}
		if (dotenv.get("RESEND_API_KEY") != null) {
			System.setProperty("RESEND_API_KEY", dotenv.get("RESEND_API_KEY"));
		}
		if (dotenv.get("RESEND_FROM") != null) {
			System.setProperty("RESEND_FROM", dotenv.get("RESEND_FROM"));
		}
		if (dotenv.get("ADMIN_EMAIL") != null) {
			System.setProperty("ADMIN_EMAIL", dotenv.get("ADMIN_EMAIL"));
		}
		
		if (dotenv.get("JWT_SECRET") != null) {
			System.setProperty("JWT_SECRET", dotenv.get("JWT_SECRET"));
		}
		
		SpringApplication.run(NamdaphaBackendApplication.class, args);

	}

}
