package com.kdt.booklog.member.service;

import com.kdt.booklog.member.domain.AuthProvider;
import com.kdt.booklog.member.domain.Member;
import com.kdt.booklog.member.dto.AuthorizeUrlResponse;
import com.kdt.booklog.member.dto.TokenResponse;
import com.kdt.booklog.member.oauth.NaverOAuthClient;
import com.kdt.booklog.member.oauth.NaverProfileResponse;
import com.kdt.booklog.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class NaverLoginService {

    private static final int NICKNAME_MAX_LENGTH = 30;
    private static final String DEFAULT_NICKNAME_PREFIX = "독자";

    private final NaverOAuthClient naverOAuthClient;
    private final MemberRepository memberRepository;
    private final TokenService tokenService;

    public AuthorizeUrlResponse getAuthorizeUrl(String state) {
        return new AuthorizeUrlResponse(naverOAuthClient.authorizeUrl(state));
    }

    // 트랜잭션을 걸지 않는다. 네이버 API를 두 번 호출하는 동안 DB 커넥션을 붙잡지 않기 위해서다.
    public TokenResponse login(String code, String state) {
        String naverAccessToken = naverOAuthClient.requestAccessToken(code, state);
        NaverProfileResponse.Profile profile = naverOAuthClient.requestProfile(naverAccessToken);

        Member member = memberRepository.findByProviderAndProviderId(AuthProvider.NAVER, profile.id())
                .orElseGet(() -> register(profile));

        return tokenService.issue(member.getId());
    }

    private Member register(NaverProfileResponse.Profile profile) {
        try {
            return memberRepository.save(Member.naver(profile.id(), nicknameOf(profile.nickname())));
        } catch (DataIntegrityViolationException e) {
            // 같은 네이버 계정의 첫 로그인이 동시에 들어와 다른 요청이 먼저 가입시킨 경우
            return memberRepository.findByProviderAndProviderId(AuthProvider.NAVER, profile.id())
                    .orElseThrow(() -> e);
        }
    }

    private String nicknameOf(String naverNickname) {
        if (naverNickname == null || naverNickname.isBlank()) {
            return DEFAULT_NICKNAME_PREFIX + ThreadLocalRandom.current().nextInt(1000, 10000);
        }
        String nickname = naverNickname.strip();
        return nickname.length() > NICKNAME_MAX_LENGTH
                ? nickname.substring(0, NICKNAME_MAX_LENGTH)
                : nickname;
    }
}