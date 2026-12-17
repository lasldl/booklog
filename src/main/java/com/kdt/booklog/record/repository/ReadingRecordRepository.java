package com.kdt.booklog.record.repository;

import com.kdt.booklog.record.domain.ReadingRecord;
import com.kdt.booklog.record.domain.Visibility;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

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
}