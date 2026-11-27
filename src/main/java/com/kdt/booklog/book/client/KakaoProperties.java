package com.kdt.booklog.book.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "kakao.api")
public record KakaoProperties(String baseUrl, String restKey) {
}