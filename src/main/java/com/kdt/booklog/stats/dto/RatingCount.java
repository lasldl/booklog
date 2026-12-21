package com.kdt.booklog.stats.dto;

public record RatingCount(
        Integer rating,
        Long count
) {
}