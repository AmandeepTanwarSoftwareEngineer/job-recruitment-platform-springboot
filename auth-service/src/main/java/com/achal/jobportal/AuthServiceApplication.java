package com.achal.jobportal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Auth service (port 8081): users, register and login. Owns the database auth_db.
// It lives in com.achal.jobportal so it also picks up the shared classes from the common module.
@SpringBootApplication
public class AuthServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(AuthServiceApplication.class, args);
	}

}
