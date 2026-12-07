package com.kdt.booklog.group.dto;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.group.domain.GroupStatus;
import com.kdt.booklog.group.domain.ReadingGroup;

import java.time.LocalDateTime;

public record GroupResponse(
        Long id,
        String title,
        String description,
        int capacity,
        int currentCount,
        GroupStatus status,
        String leaderNickname,
        BookInfo book,
        LocalDateTime createdAt
) {

    public record BookInfo(Long id, String isbn, String title, String thumbnailUrl) {
        static BookInfo from(Book book) {
            return new BookInfo(book.getId(), book.getIsbn(), book.getTitle(), book.getThumbnailUrl());
        }
    }

    public static GroupResponse from(ReadingGroup group) {
        return new GroupResponse(
                group.getId(),
                group.getTitle(),
                group.getDescription(),
                group.getCapacity(),
                group.getCurrentCount(),
                group.getStatus(),
                group.getLeader().getNickname(),
                BookInfo.from(group.getBook()),
                group.getCreatedAt()
        );
    }
}