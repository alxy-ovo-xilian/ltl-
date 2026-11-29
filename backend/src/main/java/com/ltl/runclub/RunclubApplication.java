package com.ltl.runclub;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.ltl.runclub.module.**.mapper")
public class RunclubApplication {
    public static void main(String[] args) {
        SpringApplication.run(RunclubApplication.class, args);
    }
}
