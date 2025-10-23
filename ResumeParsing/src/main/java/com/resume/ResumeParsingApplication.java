package com.resume;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@SpringBootApplication(exclude = {
	    org.springframework.boot.autoconfigure.http.client.HttpClientAutoConfiguration.class
	})
//@SpringBootApplication
public class ResumeParsingApplication {

	public static void main(String[] args) {
		SpringApplication.run(ResumeParsingApplication.class, args);
	}

}
