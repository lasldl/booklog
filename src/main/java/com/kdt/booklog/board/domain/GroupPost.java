package com.kdt.booklog.board.domain;

import com.kdt.booklog.board.exception.PostNotPinnableException;
import com.kdt.booklog.group.domain.ReadingGroup;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(indexes = @Index(name = "idx_post_group_pinned_created", columnList = "group_id, pinned, created_at"))
public class GroupPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id")
    private ReadingGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id")
    private Member author;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private PostCategory category;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false)
    private boolean pinned;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public GroupPost(ReadingGroup group, Member author, PostCategory category, String title, String content) {
        this.group = group;
        this.author = author;
        this.category = category;
        this.title = title;
        this.content = content;
        this.pinned = false;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public boolean isAuthor(Long memberId) {
        return author.getId().equals(memberId);
    }

    /**
     * 공지가 아닌 말머리로 바꾸면 고정도 함께 푼다. "공지만 고정 가능" 규칙이 수정으로 깨지지 않게 하기 위해서다.
     */
    public void update(PostCategory category, String title, String content) {
        this.category = category;
        this.title = title;
        this.content = content;
        if (category != PostCategory.NOTICE) {
            this.pinned = false;
        }
        this.updatedAt = LocalDateTime.now();
    }

    public void changePinned(boolean pinned) {
        if (pinned && category != PostCategory.NOTICE) {
            throw new PostNotPinnableException();
        }
        this.pinned = pinned;
    }
}