package com.kdt.booklog.member.oauth;

import com.fasterxml.jackson.annotation.JsonProperty;

public record NaverTokenResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("token_type") String tokenType,
        String error,
        @JsonProperty("error_description") String errorDescription
) {
}