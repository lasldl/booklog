package com.kdt.booklog.shelf.repository;

import com.kdt.booklog.shelf.domain.ReadingStatus;
import com.kdt.booklog.shelf.domain.ShelfItem;
import com.kdt.booklog.shelf.dto.ShelfBookResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ShelfItemRepository extends JpaRepository<ShelfItem, Long> {

    boolean existsByMemberIdAndBookId(Long memberId, Long bookId);

    @EntityGraph(attributePaths = "book")
    Optional<ShelfItem> findByIdAndMemberId(Long id, Long memberId);

    @EntityGraph(attributePaths = "book")
    Slice<ShelfItem> findByMemberIdOrderByUpdatedAtDescIdDesc(Long memberId, Pageable pageable);

    @EntityGraph(attributePaths = "book")
    Slice<ShelfItem> findByMemberIdAndStatusOrderByUpdatedAtDescIdDesc(
            Long memberId, ReadingStatus status, Pageable pageable);

    @Query("""
            select new com.kdt.booklog.shelf.dto.ShelfBookResponse(b.id, b.isbn, b.title)
            from ShelfItem s
            join s.book b
            where s.memberId = :memberId
            order by s.updatedAt desc, s.id desc
            """)
    List<ShelfBookResponse> findShelfBooks(@Param("memberId") Long memberId);
}