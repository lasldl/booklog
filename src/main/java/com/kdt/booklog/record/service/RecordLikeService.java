package com.kdt.booklog.record.service;

import com.kdt.booklog.record.domain.ReadingRecord;
import com.kdt.booklog.record.dto.LikeResponse;
import com.kdt.booklog.record.exception.CannotLikeOwnRecordException;
import com.kdt.booklog.record.exception.RecordNotFoundException;
import com.kdt.booklog.record.repository.ReadingRecordRepository;
import com.kdt.booklog.record.repository.RecordLikeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecordLikeService {

    private final ReadingRecordRepository recordRepository;
    private final RecordLikeRepository likeRepository;

    /**
     * 같은 사람이 여러 번 눌러도 결과는 같다(멱등). 새로 눌린 경우에만 좋아요 수를 1 올린다.
     */
    @Transactional
    public LikeResponse like(Long memberId, Long recordId) {
        ReadingRecord record = recordRepository.findByIdForUpdate(recordId)
                .filter(ReadingRecord::isPublic)
                .orElseThrow(RecordNotFoundException::new);
        if (record.isAuthor(memberId)) {
            throw new CannotLikeOwnRecordException();
        }

        if (likeRepository.insertIgnore(recordId, memberId, LocalDateTime.now()) == 1) {
            recordRepository.increaseLikeCount(recordId);
        }
        return new LikeResponse(recordId, true, recordRepository.findLikeCountById(recordId));
    }

    /**
     * 좋아요를 누른 뒤 기록이 비공개로 바뀌어도 취소는 할 수 있게, 공개 여부는 보지 않는다.
     */
    @Transactional
    public LikeResponse unlike(Long memberId, Long recordId) {
        recordRepository.findByIdForUpdate(recordId)
                .orElseThrow(RecordNotFoundException::new);

        if (likeRepository.deleteLike(recordId, memberId) == 1) {
            recordRepository.decreaseLikeCount(recordId);
        }
        return new LikeResponse(recordId, false, recordRepository.findLikeCountById(recordId));
    }

    @Transactional(readOnly = true)
    public List<Long> getLikedRecordIds(Long memberId, List<Long> recordIds) {
        if (recordIds == null || recordIds.isEmpty()) {
            return List.of();
        }
        return likeRepository.findLikedRecordIds(memberId, recordIds);
    }
}