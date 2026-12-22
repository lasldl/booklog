package com.kdt.booklog.member.service;

import com.kdt.booklog.member.domain.AuthProvider;
import com.kdt.booklog.member.domain.Member;
import com.kdt.booklog.member.dto.TokenResponse;
import com.kdt.booklog.member.oauth.NaverOAuthClient;
import com.kdt.booklog.member.oauth.NaverProfileResponse;
import com.kdt.booklog.member.repository.MemberRepository;
import com.kdt.booklog.support.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

class NaverLoginServiceTest extends IntegrationTestSupport {

    @Autowired
    private NaverLoginService naverLoginService;

    @Autowired
    private MemberRepository memberRepository;

    @MockitoBean
    private NaverOAuthClient naverOAuthClient;

    @Test
    @DisplayName("처음 네이버로 로그인하면 네이버 회원이 만들어지고 토큰이 발급된다")
    void firstLoginCreatesMember() {
        String naverId = givenNaverProfile("책벌레");

        TokenResponse tokens = naverLoginService.login("code", "state");

        assertThat(tokens.accessToken()).isNotBlank();
        assertThat(tokens.refreshToken()).isNotBlank();

        Member member = findNaverMember(naverId);
        assertThat(member.getProvider()).isEqualTo(AuthProvider.NAVER);
        assertThat(member.getNickname()).isEqualTo("책벌레");
        assertThat(member.getLoginId()).isNull();
        assertThat(member.getPassword()).isNull();
    }

    @Test
    @DisplayName("같은 네이버 계정으로 다시 로그인하면 회원이 새로 생기지 않는다")
    void secondLoginUsesSameMember() {
        String naverId = givenNaverProfile("책벌레");

        naverLoginService.login("code-1", "state-1");
        naverLoginService.login("code-2", "state-2");

        long count = memberRepository.findAll().stream()
                .filter(member -> naverId.equals(member.getProviderId()))
                .count();
        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("별명이 없으면 '독자 + 숫자 4자리' 닉네임을 만든다")
    void blankNicknameGetsDefault() {
        String naverId = givenNaverProfile(null);

        naverLoginService.login("code", "state");

        assertThat(findNaverMember(naverId).getNickname()).matches("^독자\\d{4}$");
    }

    @Test
    @DisplayName("별명이 30자를 넘으면 30자로 자른다")
    void longNicknameIsCut() {
        String naverId = givenNaverProfile("가".repeat(40));

        naverLoginService.login("code", "state");

        assertThat(findNaverMember(naverId).getNickname()).hasSize(30);
    }

    private String givenNaverProfile(String nickname) {
        String naverId = UUID.randomUUID().toString();
        given(naverOAuthClient.requestAccessToken(anyString(), anyString()))
                .willReturn("naver-access-token");
        given(naverOAuthClient.requestProfile("naver-access-token"))
                .willReturn(new NaverProfileResponse.Profile(naverId, nickname));
        return naverId;
    }

    private Member findNaverMember(String naverId) {
        return memberRepository.findByProviderAndProviderId(AuthProvider.NAVER, naverId)
                .orElseThrow();
    }
}