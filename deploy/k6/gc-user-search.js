import http from 'k6/http';
import { check, sleep } from 'k6';
import { BASE_URL, DB, randItem, seed } from './common.js';

// Сценарий «поиск пользователя» (выборка связей по индексу):
// GET /api/groups/{groupId}/users  и  GET /api/channels/{channelId}/subscribers — 50/50.
//
// Запуск (см. README): сначала с GC_PROFILE=mongo + DB=mongo, затем postgres.

export const options = {
  tags: { testid: __ENV.TESTID || `search-${DB}`, scenario: 'user-search', db: DB },
  stages: [
    { duration: '30s', target: 30 },
    { duration: '1m', target: 30 },
    { duration: '15s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<1000'],
  },
};

export function setup() {
  return seed();
}

export default function (data) {
  if (Math.random() < 0.5) {
    const res = http.get(`${BASE_URL}/api/groups/${randItem(data.groupIds)}/users`, {
      tags: { name: 'getGroupUsers' },
    });
    check(res, { 'group users status 200': (r) => r.status === 200 });
  } else {
    const res = http.get(`${BASE_URL}/api/channels/${randItem(data.channelIds)}/subscribers`, {
      tags: { name: 'getChannelSubscribers' },
    });
    check(res, { 'channel subscribers status 200': (r) => r.status === 200 });
  }
  sleep(0.5);
}
