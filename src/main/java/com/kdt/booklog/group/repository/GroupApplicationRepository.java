package com.kdt.booklog.group.repository;

import com.kdt.booklog.group.domain.ApplicationStatus;
import com.kdt.booklog.group.domain.GroupApplication;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GroupApplicationRepository extends JpaRepository<GroupApplication, Long> {

    boolean existsByGroupIdAndMemberId(Long groupId, Long memberId);

    @EntityGraph(attributePaths = "member")
    Optional<GroupApplication> findByIdAndGroupId(Long id, Long groupId);

    @EntityGraph(attributePaths = "member")
    Optional<GroupApplication> findByGroupIdAndMemberId(Long groupId, Long memberId);

    @EntityGraph(attributePaths = "member")
    List<GroupApplication> findByGroupIdOrderByRequestedAtAsc(Long groupId);

    @EntityGraph(attributePaths = "member")
    List<GroupApplication> findByGroupIdAndStatusOrderByRequestedAtAsc(Long groupId, ApplicationStatus status);
}