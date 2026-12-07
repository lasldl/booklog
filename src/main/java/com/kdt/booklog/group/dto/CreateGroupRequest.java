package com.kdt.booklog.group.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateGroupRequest(
        @NotNull Long bookId,
        @NotBlank @Size(max = 100) String title,
        @Size(max = 1000) String description,
        @NotNull @Min(2) @Max(20) Integer capacity
) {
}