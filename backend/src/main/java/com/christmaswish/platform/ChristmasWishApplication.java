package com.christmaswish.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ChristmasWishApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChristmasWishApplication.class, args);
    }
}
