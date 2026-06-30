import http from 'k6/http';
import { check, sleep } from 'k6';
import { BASE_URL, DB, randItem, seed } from './common.js';

// Сценарий «новые сообщения пользователя» (домашняя страница):
// GET /api/users/{userId}/groups-channels — агрегирующий read (группы+каналы пользователя
// со списками участников, N+1 lookups). Самый показательный для сравнения Mongo vs Postgres.
//
// Запуск (см. README): сначала с GC_PROFILE=mongo + DB=mongo, затем postgres.

export const options = {
  tags: { testid: __ENV.TESTID || `homepage-${DB}`, scenario: 'user-homepage', db: DB },
  stages: [
    { duration: '30s', target: 20 },
    { duration: '1m', target: 20 },
    { duration: '15s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<2000'],
  },
};

export function setup() {
  return seed();
}

export default function (data) {
  const userId = randItem(data.userIds);
  const res = http.get(`${BASE_URL}/api/users/${userId}/groups-channels`, {
    tags: { name: 'getUserGroupsAndChannels' },
  });
  check(res, { 'status 200': (r) => r.status === 200 });
  sleep(0.5);
}
