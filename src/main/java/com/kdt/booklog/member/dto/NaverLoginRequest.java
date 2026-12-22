package com.kdt.booklog.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NaverLoginRequest(
        @NotBlank @Size(max = 500) String code,
        @NotBlank @Size(max = 100) String state
) {
}