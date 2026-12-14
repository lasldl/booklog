import http from 'k6/http';
import { check } from 'k6';

export const options = {
    vus: 10,
    duration: '30s',
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const BOOK_ID = __ENV.BOOK_ID;
const URL = `${BASE_URL}/api/v1/books/${BOOK_ID}/records`;

export function setup() {
    if (!BOOK_ID) {
        throw new Error('BOOK_ID가 없습니다. -e BOOK_ID=책ID 로 넘겨주세요.');
    }
    const res = http.get(URL);
    if (res.status !== 200) {
        throw new Error(`사전 확인 실패: status=${res.status}, error=${res.error}`);
    }
}

export default function () {
    const res = http.get(URL);
    check(res, { 'status is 200': (r) => r.status === 200 });
}