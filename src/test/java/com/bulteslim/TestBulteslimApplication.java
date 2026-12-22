package com.bulteslim;

import org.springframework.boot.SpringApplication;

public class TestBulteslimApplication {

	public static void main(String[] args) {
		SpringApplication.from(BulteslimApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
