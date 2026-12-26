package com.rental;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@MapperScan("com.rental.mapper")
@EnableScheduling
public class RentalApplication {

    public static void main(String[] args) {
        // 统一 JVM 默认时区，保证 LocalDate.now()/LocalDateTime.now() 与数据库、Jackson 的 Asia/Shanghai 一致
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
        SpringApplication.run(RentalApplication.class, args);
    }
}
