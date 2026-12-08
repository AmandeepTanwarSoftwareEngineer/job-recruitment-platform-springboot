package com.achal.jobportal.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Notification service: no database and no HTTP API. It only listens to Kafka and sends emails.
// It lives in com.achal.jobportal.notification (not com.achal.jobportal), so it uses the event classes
// from the common module without loading its web and security setup.
@SpringBootApplication
public class NotificationServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(NotificationServiceApplication.class, args);
	}

}
