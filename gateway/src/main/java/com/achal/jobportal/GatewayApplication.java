package com.achal.jobportal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// API Gateway (port 8080): the single entry point for the frontend.
// It checks the JWT (SecurityConfig from the common module) and forwards each /api/** path
// to the service that owns it (routes in application.properties).
@SpringBootApplication
public class GatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(GatewayApplication.class, args);
	}

}
