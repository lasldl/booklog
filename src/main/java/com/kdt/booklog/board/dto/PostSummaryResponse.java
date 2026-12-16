package com.kdt.booklog.board.dto;

import java.time.LocalDateTime;

/**
 * 글 목록 한 줄. 리포지토리 쿼리에서 바로 이 생성자로 만든다(댓글 수까지 쿼리 한 번).
 */
public record PostSummaryResponse(
        Long id,
        String title,
        String authorNickname,
        boolean pinned,
        Long commentCount,
        LocalDateTime createdAt
) {
}