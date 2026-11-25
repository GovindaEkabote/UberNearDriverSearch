package com.uber.clone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RideServiceApplication {

	public static void main(String[] args) {

        SpringApplication.run(RideServiceApplication.class, args);
        System.out.println("Ride Service Started");
	}

}
