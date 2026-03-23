package com.siemapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SiemProjectApplication {

	public static void main(String[] args) {
		SpringApplication.run(SiemProjectApplication.class, args);
	}

}