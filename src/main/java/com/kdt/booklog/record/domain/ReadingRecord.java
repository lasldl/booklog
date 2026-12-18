package com.kdt.booklog.record.domain;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.member.domain.Member;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * 좋아요 수(likeCount)는 리포지토리의 원자적 UPDATE로만 바꾼다.
 * @DynamicUpdate로 바뀐 컬럼만 UPDATE해서, 기록을 수정할 때 예전 좋아요 수로 덮어쓰지 않게 한다.
 */
@Entity
@Getter
@DynamicUpdate
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(indexes = {
        @Index(name = "idx_record_book_visibility_created", columnList = "book_id, visibility, created_at"),
        @Index(name = "idx_record_book_visibility_likes", columnList = "book_id, visibility, like_count, created_at")
})
public class ReadingRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Book book;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    private Integer rating;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private Visibility visibility;

    @Column(nullable = false)
    private int likeCount;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public ReadingRecord(Member member, Book book, String content,
                         Integer rating, Visibility visibility) {
        this.member = member;
        this.book = book;
        this.content = content;
        this.rating = rating;
        this.visibility = visibility;
        this.likeCount = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public void update(String content, Integer rating, Visibility visibility) {
        this.content = content;
        this.rating = rating;
        this.visibility = visibility;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isVisibleTo(Long viewerId) {
        if (visibility == Visibility.PUBLIC) {
            return true;
        }
        return viewerId != null && viewerId.equals(member.getId());
    }

    public boolean isPublic() {
        return visibility == Visibility.PUBLIC;
    }

    public boolean isAuthor(Long memberId) {
        return member.getId().equals(memberId);
    }
}