package com.kdt.booklog.shelf.repository;

import com.kdt.booklog.shelf.domain.ReadingStatus;
import com.kdt.booklog.shelf.domain.ShelfItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShelfItemRepository extends JpaRepository<ShelfItem, Long> {

    boolean existsByMemberIdAndBookId(Long memberId, Long bookId);

    @EntityGraph(attributePaths = "book")
    Optional<ShelfItem> findByIdAndMemberId(Long id, Long memberId);

    @EntityGraph(attributePaths = "book")
    List<ShelfItem> findByMemberIdOrderByUpdatedAtDesc(Long memberId);

    @EntityGraph(attributePaths = "book")
    List<ShelfItem> findByMemberIdAndStatusOrderByUpdatedAtDesc(Long memberId, ReadingStatus status);
}