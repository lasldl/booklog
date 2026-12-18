package com.kdt.booklog.record.repository;

import com.kdt.booklog.record.domain.ReadingRecord;
import com.kdt.booklog.record.domain.Visibility;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReadingRecordRepository extends JpaRepository<ReadingRecord, Long> {

    @EntityGraph(attributePaths = {"book", "member"})
    Optional<ReadingRecord> findWithBookAndMemberById(Long id);

    @EntityGraph(attributePaths = {"book", "member"})
    Optional<ReadingRecord> findByIdAndMemberId(Long id, Long memberId);

    @EntityGraph(attributePaths = {"book", "member"})
    Slice<ReadingRecord> findByMemberIdOrderByCreatedAtDescIdDesc(Long memberId, Pageable pageable);

    @EntityGraph(attributePaths = {"book", "member"})
    Slice<ReadingRecord> findByMemberIdAndVisibilityOrderByCreatedAtDescIdDesc(
            Long memberId, Visibility visibility, Pageable pageable);

    @EntityGraph(attributePaths = {"book", "member"})
    Slice<ReadingRecord> findByBookIdAndVisibilityOrderByCreatedAtDescIdDesc(
            Long bookId, Visibility visibility, Pageable pageable);

    @EntityGraph(attributePaths = {"book", "member"})
    Slice<ReadingRecord> findByBookIdAndVisibilityOrderByLikeCountDescCreatedAtDescIdDesc(
            Long bookId, Visibility visibility, Pageable pageable);

    /**
     * 좋아요 처리 시작 시 기록 행에 배타 락을 잡는다.
     * 좋아요 INSERT가 외래 키 검사로 부모 행에 공유 락을 잡기 때문에, 락 없이 시작하면
     * 동시 요청끼리 "공유 락을 쥔 채 UPDATE를 기다리는" 교착 상태가 생길 수 있다.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReadingRecord r where r.id = :id")
    Optional<ReadingRecord> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("update ReadingRecord r set r.likeCount = r.likeCount + 1 where r.id = :id")
    int increaseLikeCount(@Param("id") Long id);

    @Modifying
    @Query("update ReadingRecord r set r.likeCount = r.likeCount - 1 where r.id = :id and r.likeCount > 0")
    int decreaseLikeCount(@Param("id") Long id);

    @Query("select r.likeCount from ReadingRecord r where r.id = :id")
    int findLikeCountById(@Param("id") Long id);
}