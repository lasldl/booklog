package com.kdt.booklog.group.domain;

import com.kdt.booklog.group.exception.AlreadyAppliedException;
import com.kdt.booklog.group.exception.ApplicationAlreadyDecidedException;
import com.kdt.booklog.group.exception.KickedFromGroupException;
import com.kdt.booklog.group.exception.NotGroupMemberException;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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

    /**
     * MySQL에서 Hibernate는 기본적으로 enum 타입 컬럼을 만든다.
     * 그러면 상태 값을 추가할 때마다 DB 컬럼을 손으로 고쳐야 하므로 VARCHAR로 고정한다.
     */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    @Column(nullable = false)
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

    public void leave(LocalDateTime now) {
        validateMember();
        this.status = ApplicationStatus.LEFT;
        this.decidedAt = now;
    }

    public void kick(LocalDateTime now) {
        validateMember();
        this.status = ApplicationStatus.KICKED;
        this.decidedAt = now;
    }

    /**
     * 같은 모임에는 신청 행이 하나뿐이다(unique 제약). 탈퇴한 사람이 다시 신청하면 그 행을 대기 상태로 되돌린다.
     */
    public void validateReapplicable() {
        if (status == ApplicationStatus.KICKED) {
            throw new KickedFromGroupException();
        }
        if (status != ApplicationStatus.LEFT) {
            throw new AlreadyAppliedException();
        }
    }

    public void reapply(LocalDateTime now) {
        validateReapplicable();
        this.status = ApplicationStatus.PENDING;
        this.requestedAt = now;
        this.decidedAt = null;
    }

    private void validateMember() {
        if (status != ApplicationStatus.APPROVED) {
            throw new NotGroupMemberException();
        }
    }
}