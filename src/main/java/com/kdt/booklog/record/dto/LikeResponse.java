package com.kdt.booklog.record.dto;

public record LikeResponse(
        Long recordId,
        boolean liked,
        int likeCount
) {
}