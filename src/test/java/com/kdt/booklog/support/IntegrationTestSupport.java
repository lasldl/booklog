package com.kdt.booklog.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(properties = {
        "jwt.secret=integration-test-only-jwt-secret-0123456789abcdef",
        "kakao.api.rest-key=integration-test-only-kakao-key",
        "naver.oauth.client-id=integration-test-only-naver-id",
        "naver.oauth.client-secret=integration-test-only-naver-secret"
})
public abstract class IntegrationTestSupport {

    @ServiceConnection
    static final MySQLContainer MYSQL =
            new MySQLContainer(DockerImageName.parse("mysql:8.4"));

    static {
        MYSQL.start();
    }
}