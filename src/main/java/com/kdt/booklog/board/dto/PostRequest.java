package com.kdt.booklog.board.dto;

import com.kdt.booklog.board.domain.PostCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PostRequest(
        @NotNull PostCategory category,
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 5000) String content
) {
}