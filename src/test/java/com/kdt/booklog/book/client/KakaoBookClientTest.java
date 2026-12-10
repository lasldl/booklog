package com.kdt.booklog.book.client;

import com.kdt.booklog.book.exception.ExternalBookApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

class KakaoBookClientTest {

    private static final String BASE_URL = "https://dapi.kakao.com";

    private MockRestServiceServer server;
    private KakaoBookClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        client = new KakaoBookClient(builder.build());
    }

    @Test
    void 정상_응답이면_검색_결과를_반환한다() {
        server.expect(requestTo(startsWith(BASE_URL + "/v3/search/book")))
                .andRespond(withSuccess("""
                        {
                          "documents": [
                            {
                              "title": "리팩토링",
                              "authors": ["마틴 파울러"],
                              "publisher": "한빛미디어",
                              "isbn": "8979149719 9788979149715",
                              "thumbnail": "",
                              "datetime": "2012-11-09T00:00:00.000+09:00"
                            }
                          ],
                          "meta": { "is_end": true, "total_count": 1 }
                        }
                        """, MediaType.APPLICATION_JSON));

        KakaoBookResponse response = client.search("리팩토링", 1, 10);

        assertThat(response.documents()).hasSize(1);
        assertThat(response.documents().get(0).isbn13()).contains("9788979149715");
        server.verify();
    }

    @Test
    void 카카오_서버_오류면_외부_API_예외로_바꾼다() {
        server.expect(requestTo(startsWith(BASE_URL)))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.search("리팩토링", 1, 10))
                .isInstanceOf(ExternalBookApiException.class);
    }

    @Test
    void 인증_실패면_외부_API_예외로_바꾼다() {
        server.expect(requestTo(startsWith(BASE_URL)))
                .andRespond(withUnauthorizedRequest());

        assertThatThrownBy(() -> client.searchByIsbn("9788979149715"))
                .isInstanceOf(ExternalBookApiException.class);
    }

    @Test
    void 응답이_지연되어_타임아웃이_나면_외부_API_예외로_바꾼다() {
        server.expect(requestTo(startsWith(BASE_URL)))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertThatThrownBy(() -> client.search("리팩토링", 1, 10))
                .isInstanceOf(ExternalBookApiException.class);
    }

    @Test
    void 성공_응답인데_본문이_비어_있으면_외부_API_예외로_바꾼다() {
        server.expect(requestTo(startsWith(BASE_URL)))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.search("리팩토링", 1, 10))
                .isInstanceOf(ExternalBookApiException.class);
    }
}