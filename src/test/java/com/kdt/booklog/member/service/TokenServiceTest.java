package com.kdt.booklog.member.service;

import com.kdt.booklog.global.security.JwtProperties;
import com.kdt.booklog.global.security.JwtProvider;
import com.kdt.booklog.global.security.TokenHasher;
import com.kdt.booklog.member.domain.RefreshToken;
import com.kdt.booklog.member.dto.TokenResponse;
import com.kdt.booklog.member.exception.InvalidRefreshTokenException;
import com.kdt.booklog.member.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private JwtProvider jwtProvider;

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties(
                "a".repeat(32), Duration.ofMinutes(30), Duration.ofDays(14));
        tokenService = new TokenService(refreshTokenRepository, jwtProvider, properties);
    }

    @Test
    void 발급한_refresh_token은_원문이_아닌_해시로_저장된다() {
        given(jwtProvider.createAccessToken(1L)).willReturn("access");

        TokenResponse response = tokenService.issue(1L);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertThat(captor.getValue().getTokenHash())
                .isNotEqualTo(response.refreshToken())
                .isEqualTo(TokenHasher.sha256(response.refreshToken()));
    }

    @Test
    void 재발급하면_기존_토큰은_삭제되고_새_토큰이_발급된다() {
        RefreshToken saved = new RefreshToken(
                1L, TokenHasher.sha256("old"), LocalDateTime.now().plusDays(1));
        given(refreshTokenRepository.findByTokenHash(TokenHasher.sha256("old")))
                .willReturn(Optional.of(saved));
        given(jwtProvider.createAccessToken(1L)).willReturn("new-access");

        TokenResponse response = tokenService.refresh("old");

        verify(refreshTokenRepository).delete(saved);
        assertThat(response.accessToken()).isEqualTo("new-access");
        assertThat(response.refreshToken()).isNotEqualTo("old");
    }

    @Test
    void 만료된_토큰으로_재발급하면_삭제하고_예외가_발생한다() {
        RefreshToken expired = new RefreshToken(
                1L, TokenHasher.sha256("old"), LocalDateTime.now().minusMinutes(1));
        given(refreshTokenRepository.findByTokenHash(TokenHasher.sha256("old")))
                .willReturn(Optional.of(expired));

        assertThatThrownBy(() -> tokenService.refresh("old"))
                .isInstanceOf(InvalidRefreshTokenException.class);
        verify(refreshTokenRepository).delete(expired);
        verifyNoInteractions(jwtProvider);
    }
}