package com.encaixe;

import org.springframework.boot.SpringApplication;

public class TestEncaixeApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(EncaixeApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
