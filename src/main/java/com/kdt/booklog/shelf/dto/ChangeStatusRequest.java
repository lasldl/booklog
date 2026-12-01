package com.kdt.booklog.shelf.dto;

import com.kdt.booklog.shelf.domain.ReadingStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(@NotNull ReadingStatus status) {
}