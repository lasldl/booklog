-- 만료 토큰 정리(delete ... where expires_at < ?)가 테이블 전체를 읽지 않도록 인덱스를 추가한다.
CREATE INDEX idx_refresh_token_expires ON refresh_token (expires_at);