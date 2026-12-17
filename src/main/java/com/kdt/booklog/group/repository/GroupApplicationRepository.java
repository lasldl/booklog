package com.kdt.booklog.group.repository;

import com.kdt.booklog.group.domain.ApplicationStatus;
import com.kdt.booklog.group.domain.GroupApplication;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GroupApplicationRepository extends JpaRepository<GroupApplication, Long> {

    boolean existsByGroupIdAndMemberId(Long groupId, Long memberId);

    boolean existsByGroupIdAndMemberIdAndStatus(Long groupId, Long memberId, ApplicationStatus status);

    @EntityGraph(attributePaths = "member")
    Optional<GroupApplication> findByIdAndGroupId(Long id, Long groupId);

    @EntityGraph(attributePaths = "member")
    Optional<GroupApplication> findByGroupIdAndMemberId(Long groupId, Long memberId);

    @EntityGraph(attributePaths = "member")
    List<GroupApplication> findByGroupIdOrderByRequestedAtAsc(Long groupId);

    @EntityGraph(attributePaths = "member")
    List<GroupApplication> findByGroupIdAndStatusOrderByRequestedAtAsc(Long groupId, ApplicationStatus status);

    @Query("""
            select a from GroupApplication a
            join fetch a.group g
            join fetch g.leader
            join fetch g.book
            where a.member.id = :memberId
            order by a.requestedAt desc, a.id desc
            """)
    Slice<GroupApplication> findMineWithGroup(@Param("memberId") Long memberId, Pageable pageable);

    @Modifying
    @Query("delete from GroupApplication a where a.group.id = :groupId")
    int bulkDeleteByGroupId(@Param("groupId") Long groupId);
}