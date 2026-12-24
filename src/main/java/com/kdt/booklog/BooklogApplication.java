package com.kdt.booklog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

import java.util.TimeZone;

// JWT만 사용하므로 Spring Boot가 만드는 기본 로그인 계정(generated security password)은 만들지 않는다.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class BooklogApplication {

    public static void main(String[] args) {
        // 서버(클라우드 VM, 컨테이너)의 시간대 설정과 관계없이 한국 시간으로 동작하게 한다.
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"));
        SpringApplication.run(BooklogApplication.class, args);
    }
}