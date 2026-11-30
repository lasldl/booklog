package com.kdt.booklog.book.client;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "kakao.api")
public record KakaoProperties(
        @NotBlank String baseUrl,
        @NotBlank String restKey
) {
}