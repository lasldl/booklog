package com.kdt.booklog.record.dto;

import com.kdt.booklog.record.domain.Visibility;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateRecordRequest(
        @NotNull Long bookId,
        @NotBlank @Size(max = 5000) String content,
        @Min(1) @Max(5) Integer rating,
        @NotNull Visibility visibility
) {
}