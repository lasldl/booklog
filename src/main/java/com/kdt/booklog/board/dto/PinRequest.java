package com.kdt.booklog.board.dto;

import jakarta.validation.constraints.NotNull;

public record PinRequest(@NotNull Boolean pinned) {
}