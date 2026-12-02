package com.caesar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CaesarApplication {

	public static void main(String[] args) {
		SpringApplication.run(CaesarApplication.class, args);
	}

}
