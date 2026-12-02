package com.ticketbook;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class TicketbookApplication {

	static {
		// Postgres 16 rejects the legacy "Asia/Calcutta" id that some JVMs report
		TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
	}

	public static void main(String[] args) {
		SpringApplication.run(TicketbookApplication.class, args);
	}
}