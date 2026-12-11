package com.kdt.booklog.shelf.service;

import com.kdt.booklog.book.client.KakaoBookClient;
import com.kdt.booklog.book.client.KakaoBookResponse;
import com.kdt.booklog.book.client.KakaoBookResponse.Document;
import com.kdt.booklog.book.client.KakaoBookResponse.Meta;
import com.kdt.booklog.book.repository.BookRepository;
import com.kdt.booklog.shelf.domain.ReadingStatus;
import com.kdt.booklog.shelf.dto.AddShelfRequest;
import com.kdt.booklog.shelf.repository.ShelfItemRepository;
import com.kdt.booklog.support.IntegrationTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

class ShelfAddIntegrationTest extends IntegrationTestSupport {

    private static final String ISBN = "9788979149715";
    private static final KakaoBookResponse KAKAO_RESPONSE = new KakaoBookResponse(
            List.of(new Document(
                    "리팩토링",
                    List.of("마틴 파울러"),
                    "한빛미디어",
                    "8979149719 " + ISBN,
                    "",
                    "2012-11-09T00:00:00.000+09:00")),
            new Meta(true, 1));

    @MockitoBean
    private KakaoBookClient kakaoBookClient;

    @Autowired
    private ShelfService shelfService;

    @Autowired
    private ShelfItemRepository shelfItemRepository;

    @Autowired
    private BookRepository bookRepository;

    @AfterEach
    void tearDown() {
        shelfItemRepository.deleteAllInBatch();
        bookRepository.deleteAllInBatch();
    }

    @Test
    void 카카오_API를_호출하는_동안에는_트랜잭션이_열려_있지_않다() {
        AtomicBoolean transactionActive = new AtomicBoolean();
        given(kakaoBookClient.searchByIsbn(ISBN)).willAnswer(invocation -> {
            transactionActive.set(TransactionSynchronizationManager.isActualTransactionActive());
            return KAKAO_RESPONSE;
        });

        shelfService.add(1L, new AddShelfRequest(ISBN, ReadingStatus.WANT_TO_READ));

        assertThat(transactionActive.get()).isFalse();
    }

    @Test
    void 여러_명이_처음_담기는_같은_책을_동시에_담아도_모두_성공하고_책은_하나만_저장된다()
            throws InterruptedException {
        given(kakaoBookClient.searchByIsbn(ISBN)).willAnswer(invocation -> {
            Thread.sleep(100);
            return KAKAO_RESPONSE;
        });

        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threadCount);
        AtomicInteger success = new AtomicInteger();
        Queue<String> failures = new ConcurrentLinkedQueue<>();

        for (int i = 0; i < threadCount; i++) {
            long memberId = i + 1;
            executor.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    shelfService.add(memberId, new AddShelfRequest(ISBN, ReadingStatus.WANT_TO_READ));
                    success.incrementAndGet();
                } catch (Exception e) {
                    failures.add(e.getClass().getSimpleName());
                } finally {
                    done.countDown();
                }
            });
        }

        ready.await();
        start.countDown();
        done.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        System.out.printf("성공 %d건, 실패 %s / book %d건, shelf_item %d건%n",
                success.get(), failures, bookRepository.count(), shelfItemRepository.count());

        assertThat(success.get()).isEqualTo(threadCount);
        assertThat(bookRepository.count()).isEqualTo(1);
        assertThat(shelfItemRepository.count()).isEqualTo(threadCount);
    }
}