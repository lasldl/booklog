package com.kdt.booklog.stats.service;

import com.kdt.booklog.shelf.domain.ReadingStatus;
import com.kdt.booklog.stats.dto.MonthlyCount;
import com.kdt.booklog.stats.dto.RatingCount;
import com.kdt.booklog.stats.dto.ReadingStatsResponse;
import com.kdt.booklog.stats.dto.ReadingStatsResponse.Summary;
import com.kdt.booklog.stats.repository.StatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final StatsRepository statsRepository;

    @Transactional(readOnly = true)
    public ReadingStatsResponse getStats(Long memberId, int year) {
        LocalDate startDate = LocalDate.of(year, 1, 1);
        LocalDate endDate = startDate.plusYears(1);
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atStartOfDay();

        Summary summary = new Summary(
                0,
                statsRepository.countRecords(memberId, start, end),
                statsRepository.countShelfByStatus(memberId, ReadingStatus.READING),
                statsRepository.countShelfByStatus(memberId, ReadingStatus.WANT_TO_READ)
        );

        List<MonthlyCount> monthly = fillMonths(statsRepository.countFinishedByMonth(memberId, startDate, endDate));
        long finished = monthly.stream().mapToLong(MonthlyCount::count).sum();

        return new ReadingStatsResponse(
                year,
                availableYears(memberId, year),
                new Summary(finished, summary.records(), summary.reading(), summary.wantToRead()),
                monthly,
                fillRatings(statsRepository.countRatings(memberId, start, end))
        );
    }

    /**
     * 1~12월을 모두 만들고, 완독이 없는 달은 0으로 채운다.
     */
    private List<MonthlyCount> fillMonths(List<MonthlyCount> counts) {
        Map<Integer, Long> byMonth = counts.stream()
                .collect(Collectors.toMap(MonthlyCount::month, MonthlyCount::count));
        return IntStream.rangeClosed(1, 12)
                .mapToObj(month -> new MonthlyCount(month, byMonth.getOrDefault(month, 0L)))
                .toList();
    }

    /**
     * 5점부터 1점까지 모두 만들고, 없는 점수는 0으로 채운다.
     */
    private List<RatingCount> fillRatings(List<RatingCount> counts) {
        Map<Integer, Long> byRating = counts.stream()
                .collect(Collectors.toMap(RatingCount::rating, RatingCount::count));
        List<RatingCount> result = new ArrayList<>();
        for (int rating = 5; rating >= 1; rating--) {
            result.add(new RatingCount(rating, byRating.getOrDefault(rating, 0L)));
        }
        return result;
    }

    /**
     * 데이터가 있는 연도 + 올해 + 지금 보고 있는 연도. 큰 연도가 앞에 온다.
     */
    private List<Integer> availableYears(Long memberId, int selectedYear) {
        TreeSet<Integer> years = new TreeSet<>(statsRepository.findActiveYears(memberId));
        years.add(LocalDate.now().getYear());
        years.add(selectedYear);
        return List.copyOf(years.descendingSet());
    }
}