package com.kdt.booklog.group.domain;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.group.exception.GroupFullException;
import com.kdt.booklog.group.exception.GroupNotRecruitingException;
import com.kdt.booklog.member.domain.Member;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReadingGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "leader_id")
    private Member leader;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Book book;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false)
    private int currentCount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private GroupStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public ReadingGroup(Member leader, Book book, String title, String description, int capacity) {
        this.leader = leader;
        this.book = book;
        this.title = title;
        this.description = description;
        this.capacity = capacity;
        this.currentCount = 1;
        this.status = GroupStatus.RECRUITING;
        this.createdAt = LocalDateTime.now();
    }

    public boolean isLeader(Long memberId) {
        return leader.getId().equals(memberId);
    }

    public void validateRecruiting() {
        if (status != GroupStatus.RECRUITING) {
            throw new GroupNotRecruitingException();
        }
    }

    public void close() {
        validateRecruiting();
        this.status = GroupStatus.CLOSED;
    }

    public void reopen() {
        if (status == GroupStatus.RECRUITING) {
            return;
        }
        if (currentCount >= capacity) {
            throw new GroupFullException();
        }
        this.status = GroupStatus.RECRUITING;
    }

    public void increaseCount() {
        if (currentCount >= capacity) {
            throw new GroupFullException();
        }
        this.currentCount++;
        if (currentCount == capacity) {
            this.status = GroupStatus.CLOSED;
        }
    }

    /**
     * 탈퇴·추방으로 인원이 줄어도 모집 상태는 바꾸지 않는다. 다시 받으려면 모임장이 reopen 한다.
     */
    public void decreaseCount() {
        if (currentCount <= 1) {
            throw new IllegalStateException("모임장은 항상 인원에 포함되어야 합니다.");
        }
        this.currentCount--;
    }
}