package org.example.demo123456;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("org.example.demo123456.mapper")
public class Demo123456Application {
    public static void main(String[] args) {
        SpringApplication.run(Demo123456Application.class, args);
    }

}
