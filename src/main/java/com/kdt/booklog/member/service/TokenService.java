package com.kdt.booklog.member.service;

import com.kdt.booklog.global.security.JwtProperties;
import com.kdt.booklog.global.security.JwtProvider;
import com.kdt.booklog.global.security.TokenHasher;
import com.kdt.booklog.member.domain.RefreshToken;
import com.kdt.booklog.member.dto.TokenResponse;
import com.kdt.booklog.member.exception.InvalidRefreshTokenException;
import com.kdt.booklog.member.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class TokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProvider jwtProvider;
    private final JwtProperties jwtProperties;

    @Transactional
    public TokenResponse issue(Long memberId) {
        String rawRefreshToken = generateRawToken();
        refreshTokenRepository.save(new RefreshToken(
                memberId,
                TokenHasher.sha256(rawRefreshToken),
                LocalDateTime.now().plus(jwtProperties.refreshTokenTtl())
        ));
        return new TokenResponse(jwtProvider.createAccessToken(memberId), rawRefreshToken);
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public TokenResponse refresh(String rawRefreshToken) {
        RefreshToken saved = refreshTokenRepository
                .findByTokenHash(TokenHasher.sha256(rawRefreshToken))
                .orElseThrow(InvalidRefreshTokenException::new);

        refreshTokenRepository.delete(saved);

        if (saved.isExpired(LocalDateTime.now())) {
            throw new InvalidRefreshTokenException();
        }
        return issue(saved.getMemberId());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenRepository.findByTokenHash(TokenHasher.sha256(rawRefreshToken))
                .ifPresent(refreshTokenRepository::delete);
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}