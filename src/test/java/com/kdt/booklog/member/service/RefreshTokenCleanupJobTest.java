package com.kdt.booklog.member.service;

import com.kdt.booklog.member.domain.RefreshToken;
import com.kdt.booklog.member.repository.RefreshTokenRepository;
import com.kdt.booklog.support.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenCleanupJobTest extends IntegrationTestSupport {

    @Autowired
    private RefreshTokenCleanupJob cleanupJob;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Test
    @DisplayName("만료된 refresh token만 지우고 아직 유효한 토큰은 남긴다")
    void deletesOnlyExpiredTokens() {
        LocalDateTime now = LocalDateTime.now();
        RefreshToken expired = refreshTokenRepository.save(
                new RefreshToken(1L, randomHash(), now.minusMinutes(1)));
        RefreshToken valid = refreshTokenRepository.save(
                new RefreshToken(1L, randomHash(), now.plusDays(1)));

        cleanupJob.deleteExpiredTokens();

        assertThat(refreshTokenRepository.findById(expired.getId())).isEmpty();
        assertThat(refreshTokenRepository.findById(valid.getId())).isPresent();
    }

    private String randomHash() {
        return UUID.randomUUID().toString();
    }
}