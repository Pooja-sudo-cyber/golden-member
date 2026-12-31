package com.cbchp.golden;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

// No user store: callers authenticate with bearer tokens only.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class GoldenMemberServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GoldenMemberServiceApplication.class, args);
    }
}
