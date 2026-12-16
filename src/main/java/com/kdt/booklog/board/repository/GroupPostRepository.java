package com.kdt.booklog.board.repository;

import com.kdt.booklog.board.domain.GroupPost;
import com.kdt.booklog.board.dto.PostSummaryResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface GroupPostRepository extends JpaRepository<GroupPost, Long> {

    @EntityGraph(attributePaths = "author")
    Optional<GroupPost> findByIdAndGroupId(Long id, Long groupId);

    @Query("""
            select new com.kdt.booklog.board.dto.PostSummaryResponse(
                p.id, p.title, a.nickname, p.pinned, count(c.id), p.createdAt)
            from GroupPost p
            join p.author a
            left join PostComment c on c.post = p
            where p.group.id = :groupId
            group by p.id, p.title, a.nickname, p.pinned, p.createdAt
            order by p.pinned desc, p.createdAt desc, p.id desc
            """)
    Slice<PostSummaryResponse> findSummaries(@Param("groupId") Long groupId, Pageable pageable);

    @Modifying
    @Query("delete from GroupPost p where p.group.id = :groupId")
    int bulkDeleteByGroupId(@Param("groupId") Long groupId);
}