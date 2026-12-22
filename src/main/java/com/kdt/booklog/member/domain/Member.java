package com.kdt.booklog.member.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_member_provider",
        columnNames = {"provider", "provider_id"}))
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 아이디로 가입한 회원만 값이 있다. 네이버 회원은 null
    @Column(unique = true, length = 50)
    private String loginId;

    // 아이디로 가입한 회원만 값이 있다. 네이버 회원은 null
    @Column
    private String password;

    @Column(nullable = false, length = 30)
    private String nickname;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private AuthProvider provider;

    // 네이버 회원 고유 id. 아이디 회원은 null
    @Column(length = 100)
    private String providerId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Member(String loginId, String encodedPassword, String nickname) {
        this.loginId = loginId;
        this.password = encodedPassword;
        this.nickname = nickname;
        this.provider = AuthProvider.LOCAL;
        this.createdAt = LocalDateTime.now();
    }

    public static Member naver(String providerId, String nickname) {
        Member member = new Member();
        member.provider = AuthProvider.NAVER;
        member.providerId = providerId;
        member.nickname = nickname;
        member.createdAt = LocalDateTime.now();
        return member;
    }

    public boolean hasPassword() {
        return password != null;
    }
}