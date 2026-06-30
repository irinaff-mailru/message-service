import http from 'k6/http';

// Базовый URL SUT (groups-channels-service). По умолчанию — порт из docker-compose.
export const BASE_URL = (() => {
  const host = `${__ENV.LOAD_HOST || 'localhost:8085'}`;
  return host.startsWith('http://') ? host : `http://${host}`;
})();

// Метка активного хранилища (mongo|postgres) — уходит в теги k6 для A/B-сравнения в Grafana.
export const DB = __ENV.DB || 'unknown';

export const POST_PARAMS = { headers: { 'Content-Type': 'application/json' } };

export function randItem(arr) {
  return arr[Math.floor(Math.random() * arr.length)];
}

const rnd = (n) => Math.floor(Math.random() * n);

/**
 * Источник id для нагрузки. По умолчанию сидит свежие данные (seed()).
 * При REUSE_SEEDED=true НЕ сидит, а берёт id по соглашению об именах из benchmark-seed
 * (bench-group-N / bench-channel-N / bench-user-N) — чтобы нагрузка шла по уже заполненной
 * «большой» базе. Размеры пула — те же env, что у seed.sh.
 */
export function targets() {
  if (`${__ENV.REUSE_SEEDED}` === 'true') {
    return {
      reuse: true,
      users: parseInt(__ENV.SEED_USERS || '1000000', 10),
      groups: parseInt(__ENV.SEED_GROUPS || '100000', 10),
      channels: parseInt(__ENV.SEED_CHANNELS || '100000', 10),
    };
  }
  return Object.assign({ reuse: false }, seed());
}

export function randUser(t) {
  return t.reuse ? `bench-user-${rnd(t.users)}` : randItem(t.userIds);
}
export function randGroup(t) {
  return t.reuse ? `bench-group-${rnd(t.groups)}` : randItem(t.groupIds);
}
export function randChannel(t) {
  return t.reuse ? `bench-channel-${rnd(t.channels)}` : randItem(t.channelIds);
}

// n уникальных случайных элементов (или сколько есть).
function pickN(arr, n) {
  const copy = arr.slice();
  const out = [];
  const count = Math.min(n, copy.length);
  for (let i = 0; i < count; i++) {
    out.push(copy.splice(Math.floor(Math.random() * copy.length), 1)[0]);
  }
  return out;
}

/**
 * Сид данных в АКТИВНУЮ БД сервиса (через REST). Вызывается в setup() — один раз на прогон,
 * поэтому данные ложатся именно в ту БД, что выбрана профилем (mongo|postgres).
 * Возвращает валидные id для read-нагрузки.
 */
export function seed() {
  const users = parseInt(__ENV.SEED_USERS || '50', 10);
  const groups = parseInt(__ENV.SEED_GROUPS || '20', 10);
  const groupSize = parseInt(__ENV.SEED_GROUP_SIZE || '30', 10);
  const channels = parseInt(__ENV.SEED_CHANNELS || '20', 10);
  const channelSubs = parseInt(__ENV.SEED_CHANNEL_SUBS || '30', 10);

  const userIds = Array.from({ length: users }, (_, i) => `bench-user-${i}`);
  const groupIds = [];
  const channelIds = [];

  for (let g = 0; g < groups; g++) {
    const body = JSON.stringify({
      name: `bench-group-${g}`,
      ownerId: randItem(userIds),
      participantIds: pickN(userIds, groupSize),
    });
    const res = http.post(`${BASE_URL}/api/groups`, body, POST_PARAMS);
    if (res.status === 201) groupIds.push(JSON.parse(res.body).groupId);
  }

  for (let c = 0; c < channels; c++) {
    const res = http.post(`${BASE_URL}/api/channels`, JSON.stringify({
      name: `bench-channel-${c}`,
      ownerId: randItem(userIds),
    }), POST_PARAMS);
    if (res.status !== 201) continue;
    const channelId = JSON.parse(res.body).channelId;
    channelIds.push(channelId);
    for (const u of pickN(userIds, channelSubs)) {
      http.post(`${BASE_URL}/api/channels/${channelId}/subscribers`,
        JSON.stringify({ userId: u }), POST_PARAMS);
    }
  }

  console.log(`seed[db=${DB}]: groups=${groupIds.length} channels=${channelIds.length} users=${userIds.length}`);
  return { userIds, groupIds, channelIds };
}
