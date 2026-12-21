package com.kdt.booklog.stats.dto;

import java.util.List;

public record ReadingStatsResponse(
        int year,
        List<Integer> years,
        Summary summary,
        List<MonthlyCount> monthlyFinished,
        List<RatingCount> ratings
) {

    /**
     * finished, records는 선택한 연도 기준, reading, wantToRead는 지금 서재 상태 기준이다.
     */
    public record Summary(
            long finished,
            long records,
            long reading,
            long wantToRead
    ) {
    }
}