package com.kdt.booklog.book.client;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "kakao.api")
public record KakaoProperties(
        @NotBlank String baseUrl,
        @NotBlank String restKey,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout
) {
}