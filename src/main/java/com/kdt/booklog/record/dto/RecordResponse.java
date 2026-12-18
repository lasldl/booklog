package com.kdt.booklog.record.dto;

import com.kdt.booklog.record.domain.ReadingRecord;
import com.kdt.booklog.record.domain.Visibility;

import java.time.LocalDateTime;

public record RecordResponse(
        Long id,
        Long bookId,
        String bookTitle,
        Long writerId,
        String writerNickname,
        String content,
        Integer rating,
        Visibility visibility,
        int likeCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static RecordResponse from(ReadingRecord record) {
        return new RecordResponse(
                record.getId(),
                record.getBook().getId(),
                record.getBook().getTitle(),
                record.getMember().getId(),
                record.getMember().getNickname(),
                record.getContent(),
                record.getRating(),
                record.getVisibility(),
                record.getLikeCount(),
                record.getCreatedAt(),
                record.getUpdatedAt()
        );
    }
}