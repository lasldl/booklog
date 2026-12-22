package com.kdt.booklog.member.repository;

import com.kdt.booklog.member.domain.AuthProvider;
import com.kdt.booklog.member.domain.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    boolean existsByLoginId(String loginId);

    Optional<Member> findByLoginId(String loginId);

    Optional<Member> findByProviderAndProviderId(AuthProvider provider, String providerId);
}