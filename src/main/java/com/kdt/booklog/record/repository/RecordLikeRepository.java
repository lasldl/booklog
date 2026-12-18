package com.kdt.booklog.record.repository;

import com.kdt.booklog.record.domain.RecordLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RecordLikeRepository extends JpaRepository<RecordLike, Long> {

    /**
     * 이미 같은 (기록, 회원) 좋아요가 있으면 unique 제약 때문에 무시되고 0을 돌려준다.
     * 새로 저장되면 1을 돌려준다. 예외가 나지 않으므로 트랜잭션이 롤백 전용 상태가 되지 않는다.
     */
    @Modifying
    @Query(value = """
            insert ignore into record_like (record_id, member_id, created_at)
            values (:recordId, :memberId, now(6))
            """, nativeQuery = true)
    int insertIgnore(@Param("recordId") Long recordId, @Param("memberId") Long memberId);

    @Modifying
    @Query("delete from RecordLike l where l.record.id = :recordId and l.member.id = :memberId")
    int deleteLike(@Param("recordId") Long recordId, @Param("memberId") Long memberId);

    @Modifying
    @Query("delete from RecordLike l where l.record.id = :recordId")
    int bulkDeleteByRecordId(@Param("recordId") Long recordId);

    @Query("select l.record.id from RecordLike l where l.member.id = :memberId and l.record.id in :recordIds")
    List<Long> findLikedRecordIds(@Param("memberId") Long memberId,
                                  @Param("recordIds") Collection<Long> recordIds);

    long countByRecordId(Long recordId);
}