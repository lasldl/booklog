package com.kdt.booklog.group.domain;

import com.kdt.booklog.group.exception.ApplicationAlreadyDecidedException;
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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"group_id", "member_id"}))
public class GroupApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id")
    private ReadingGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime requestedAt;

    private LocalDateTime decidedAt;

    private GroupApplication(ReadingGroup group, Member member,
                             ApplicationStatus status, LocalDateTime now) {
        this.group = group;
        this.member = member;
        this.status = status;
        this.requestedAt = now;
        this.decidedAt = (status == ApplicationStatus.PENDING) ? null : now;
    }

    public static GroupApplication pending(ReadingGroup group, Member member, LocalDateTime now) {
        return new GroupApplication(group, member, ApplicationStatus.PENDING, now);
    }

    public static GroupApplication leaderOf(ReadingGroup group, Member leader, LocalDateTime now) {
        return new GroupApplication(group, leader, ApplicationStatus.APPROVED, now);
    }

    public void validatePending() {
        if (status != ApplicationStatus.PENDING) {
            throw new ApplicationAlreadyDecidedException();
        }
    }

    public void approve(LocalDateTime now) {
        validatePending();
        this.status = ApplicationStatus.APPROVED;
        this.decidedAt = now;
    }

    public void reject(LocalDateTime now) {
        validatePending();
        this.status = ApplicationStatus.REJECTED;
        this.decidedAt = now;
    }
}