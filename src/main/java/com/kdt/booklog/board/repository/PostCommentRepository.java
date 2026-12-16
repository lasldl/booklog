package com.kdt.booklog.board.repository;

import com.kdt.booklog.board.domain.PostComment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PostCommentRepository extends JpaRepository<PostComment, Long> {

    @EntityGraph(attributePaths = "author")
    List<PostComment> findByPostIdOrderByCreatedAtAscIdAsc(Long postId);

    @EntityGraph(attributePaths = "author")
    Optional<PostComment> findByIdAndPostId(Long id, Long postId);

    @Modifying
    @Query("delete from PostComment c where c.post.id = :postId")
    int bulkDeleteByPostId(@Param("postId") Long postId);

    @Modifying
    @Query("""
            delete from PostComment c
            where c.post.id in (select p.id from GroupPost p where p.group.id = :groupId)
            """)
    int bulkDeleteByGroupId(@Param("groupId") Long groupId);
}