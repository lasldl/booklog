package com.kdt.booklog.stats.dto;

public record MonthlyCount(
        Integer month,
        Long count
) {
}