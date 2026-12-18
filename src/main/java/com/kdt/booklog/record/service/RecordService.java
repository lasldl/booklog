package com.kdt.booklog.record.service;

import com.kdt.booklog.book.domain.Book;
import com.kdt.booklog.book.repository.BookRepository;
import com.kdt.booklog.global.dto.PageResponse;
import com.kdt.booklog.member.domain.Member;
import com.kdt.booklog.member.repository.MemberRepository;
import com.kdt.booklog.record.domain.ReadingRecord;
import com.kdt.booklog.record.domain.RecordSort;
import com.kdt.booklog.record.domain.Visibility;
import com.kdt.booklog.record.dto.CreateRecordRequest;
import com.kdt.booklog.record.dto.RecordResponse;
import com.kdt.booklog.record.dto.UpdateRecordRequest;
import com.kdt.booklog.record.exception.BookNotOnShelfException;
import com.kdt.booklog.record.exception.RecordNotFoundException;
import com.kdt.booklog.record.repository.ReadingRecordRepository;
import com.kdt.booklog.record.repository.RecordLikeRepository;
import com.kdt.booklog.shelf.repository.ShelfItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecordService {

    private final ReadingRecordRepository recordRepository;
    private final RecordLikeRepository likeRepository;
    private final ShelfItemRepository shelfItemRepository;
    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public RecordResponse create(Long memberId, CreateRecordRequest request) {
        if (!shelfItemRepository.existsByMemberIdAndBookId(memberId, request.bookId())) {
            throw new BookNotOnShelfException();
        }

        Member member = memberRepository.getReferenceById(memberId);
        Book book = bookRepository.getReferenceById(request.bookId());

        ReadingRecord record = recordRepository.save(new ReadingRecord(
                member, book, request.content(), request.rating(), request.visibility()));
        return RecordResponse.from(record);
    }

    @Transactional(readOnly = true)
    public RecordResponse getOne(Long viewerId, Long recordId) {
        return recordRepository.findWithBookAndMemberById(recordId)
                .filter(record -> record.isVisibleTo(viewerId))
                .map(RecordResponse::from)
                .orElseThrow(RecordNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public PageResponse<RecordResponse> getMyRecords(Long memberId, Visibility visibility, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size);
        return PageResponse.of(
                (visibility == null)
                        ? recordRepository.findByMemberIdOrderByCreatedAtDescIdDesc(memberId, pageable)
                        : recordRepository.findByMemberIdAndVisibilityOrderByCreatedAtDescIdDesc(memberId, visibility, pageable),
                RecordResponse::from
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<RecordResponse> getPublicRecordsOfBook(Long bookId, RecordSort sort, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size);
        return PageResponse.of(
                (sort == RecordSort.LIKES)
                        ? recordRepository.findByBookIdAndVisibilityOrderByLikeCountDescCreatedAtDescIdDesc(
                        bookId, Visibility.PUBLIC, pageable)
                        : recordRepository.findByBookIdAndVisibilityOrderByCreatedAtDescIdDesc(
                        bookId, Visibility.PUBLIC, pageable),
                RecordResponse::from
        );
    }

    @Transactional
    public RecordResponse update(Long memberId, Long recordId, UpdateRecordRequest request) {
        ReadingRecord record = findOwnedRecord(memberId, recordId);
        record.update(request.content(), request.rating(), request.visibility());
        return RecordResponse.from(record);
    }

    /**
     * 좋아요가 외래 키로 기록을 가리키므로 좋아요를 먼저 지운다.
     */
    @Transactional
    public void delete(Long memberId, Long recordId) {
        ReadingRecord record = findOwnedRecord(memberId, recordId);
        likeRepository.bulkDeleteByRecordId(recordId);
        recordRepository.delete(record);
    }

    private ReadingRecord findOwnedRecord(Long memberId, Long recordId) {
        return recordRepository.findByIdAndMemberId(recordId, memberId)
                .orElseThrow(RecordNotFoundException::new);
    }
}