package com.kdt.booklog.shelf.dto;

import com.kdt.booklog.shelf.domain.ReadingStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AddShelfRequest(
        @NotBlank
        @Pattern(regexp = "^\\d{13}$", message = "ISBN은 13자리 숫자여야 합니다.")
        String isbn,

        @NotNull
        ReadingStatus status
) {
}