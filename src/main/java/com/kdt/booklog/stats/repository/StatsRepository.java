package com.kdt.booklog.stats.repository;

import com.kdt.booklog.shelf.domain.ReadingStatus;
import com.kdt.booklog.stats.dto.MonthlyCount;
import com.kdt.booklog.stats.dto.RatingCount;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.TreeSet;

/**
 * 통계 화면 전용 조회 리포지토리. 서재와 기록을 집계만 하고, 데이터를 바꾸지 않는다.
 * 기간 조건은 year(컬럼) = ? 대신 범위(>= 시작, < 끝)로 걸어서 컬럼 인덱스를 쓸 수 있게 한다.
 */
@Repository
@RequiredArgsConstructor
public class StatsRepository {

    private final EntityManager em;

    public List<MonthlyCount> countFinishedByMonth(Long memberId, LocalDate start, LocalDate end) {
        return em.createQuery("""
                        select new com.kdt.booklog.stats.dto.MonthlyCount(month(s.finishedAt), count(s))
                        from ShelfItem s
                        where s.memberId = :memberId
                          and s.finishedAt >= :start and s.finishedAt < :end
                        group by month(s.finishedAt)
                        """, MonthlyCount.class)
                .setParameter("memberId", memberId)
                .setParameter("start", start)
                .setParameter("end", end)
                .getResultList();
    }

    public List<RatingCount> countRatings(Long memberId, LocalDateTime start, LocalDateTime end) {
        return em.createQuery("""
                        select new com.kdt.booklog.stats.dto.RatingCount(r.rating, count(r))
                        from ReadingRecord r
                        where r.member.id = :memberId
                          and r.rating is not null
                          and r.createdAt >= :start and r.createdAt < :end
                        group by r.rating
                        """, RatingCount.class)
                .setParameter("memberId", memberId)
                .setParameter("start", start)
                .setParameter("end", end)
                .getResultList();
    }

    public long countRecords(Long memberId, LocalDateTime start, LocalDateTime end) {
        return em.createQuery("""
                        select count(r) from ReadingRecord r
                        where r.member.id = :memberId
                          and r.createdAt >= :start and r.createdAt < :end
                        """, Long.class)
                .setParameter("memberId", memberId)
                .setParameter("start", start)
                .setParameter("end", end)
                .getSingleResult();
    }

    public long countShelfByStatus(Long memberId, ReadingStatus status) {
        return em.createQuery("""
                        select count(s) from ShelfItem s
                        where s.memberId = :memberId and s.status = :status
                        """, Long.class)
                .setParameter("memberId", memberId)
                .setParameter("status", status)
                .getSingleResult();
    }

    /**
     * 완독한 책이나 기록이 있는 연도들. 큰 연도가 앞에 온다.
     */
    public List<Integer> findActiveYears(Long memberId) {
        List<Integer> finishedYears = em.createQuery("""
                        select distinct year(s.finishedAt) from ShelfItem s
                        where s.memberId = :memberId and s.finishedAt is not null
                        """, Integer.class)
                .setParameter("memberId", memberId)
                .getResultList();
        List<Integer> recordYears = em.createQuery("""
                        select distinct year(r.createdAt) from ReadingRecord r
                        where r.member.id = :memberId
                        """, Integer.class)
                .setParameter("memberId", memberId)
                .getResultList();

        TreeSet<Integer> years = new TreeSet<>(finishedYears);
        years.addAll(recordYears);
        return List.copyOf(years.descendingSet());
    }
}