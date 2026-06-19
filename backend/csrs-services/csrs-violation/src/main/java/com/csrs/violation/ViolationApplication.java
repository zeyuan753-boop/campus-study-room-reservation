package com.csrs.violation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication(scanBasePackages = "com.csrs")
@EnableDiscoveryClient
public class ViolationApplication {
    public static void main(String[] args) {
        SpringApplication.run(ViolationApplication.class, args);
    }
}
