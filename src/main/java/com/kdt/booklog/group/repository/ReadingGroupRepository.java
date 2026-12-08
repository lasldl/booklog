package com.kdt.booklog.group.repository;

import com.kdt.booklog.group.domain.GroupStatus;
import com.kdt.booklog.group.domain.ReadingGroup;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReadingGroupRepository extends JpaRepository<ReadingGroup, Long> {

    @EntityGraph(attributePaths = {"leader", "book"})
    Optional<ReadingGroup> findWithLeaderAndBookById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from ReadingGroup g where g.id = :id")
    Optional<ReadingGroup> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("""
            update ReadingGroup g
            set g.currentCount = g.currentCount + 1
            where g.id = :id and g.currentCount < g.capacity
            """)
    int increaseCountIfAvailable(@Param("id") Long id);

    @Modifying
    @Query("""
            update ReadingGroup g
            set g.status = :closed
            where g.id = :id and g.currentCount >= g.capacity
            """)
    int closeIfFull(@Param("id") Long id, @Param("closed") GroupStatus closed);

    @Query("""
            select g from ReadingGroup g
            join fetch g.leader
            join fetch g.book
            where (:bookId is null or g.book.id = :bookId)
              and (:status is null or g.status = :status)
            order by g.createdAt desc
            """)
    List<ReadingGroup> search(@Param("bookId") Long bookId,
                              @Param("status") GroupStatus status);
}