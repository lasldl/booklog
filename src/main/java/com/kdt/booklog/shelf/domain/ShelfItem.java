package com.kdt.booklog.shelf.domain;

import com.kdt.booklog.book.domain.Book;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"member_id", "book_id"}))
public class ShelfItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Book book;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ReadingStatus status;

    private LocalDate startedAt;
    private LocalDate finishedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public ShelfItem(Long memberId, Book book, ReadingStatus status, LocalDate today) {
        this.memberId = memberId;
        this.book = book;
        this.createdAt = LocalDateTime.now();
        changeStatus(status, today);
    }

    public void changeStatus(ReadingStatus newStatus, LocalDate today) {
        switch (newStatus) {
            case WANT_TO_READ -> {
                this.startedAt = null;
                this.finishedAt = null;
            }
            case READING -> {
                if (this.startedAt == null) {
                    this.startedAt = today;
                }
                this.finishedAt = null;
            }
            case FINISHED -> {
                if (this.startedAt == null) {
                    this.startedAt = today;
                }
                this.finishedAt = today;
            }
        }
        this.status = newStatus;
        this.updatedAt = LocalDateTime.now();
    }
}