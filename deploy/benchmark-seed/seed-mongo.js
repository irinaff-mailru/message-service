// Заполнение MongoDB-хранилища groups-channels тестовыми данными (~10M документов-связей).
// Батчевый insertMany({ordered:false}); индексы строятся ПОСЛЕ загрузки (так быстрее).
// Параметры приходят через --eval "var USERS=...,GROUPS=...,GSIZE=...,CHANNELS=...,CSUBS=...;"
// (см. seed.sh); ниже — дефолты на случай прямого запуска.
const _USERS    = typeof USERS    !== 'undefined' ? USERS    : 1000000;
const _GROUPS   = typeof GROUPS   !== 'undefined' ? GROUPS   : 100000;
const _GSIZE    = typeof GSIZE    !== 'undefined' ? GSIZE    : 50;
const _CHANNELS = typeof CHANNELS !== 'undefined' ? CHANNELS : 100000;
const _CSUBS    = typeof CSUBS    !== 'undefined' ? CSUBS    : 50;
const _BATCH    = typeof BATCH    !== 'undefined' ? BATCH    : 50000;
// Доп. индекс {userId:1} для findByUserId. Приложение его НЕ объявляет (только compound
// (groupId,userId) + hashed groupId) → без него «домашняя страница» на больших данных = COLLSCAN.
// Включён по умолчанию для паритета с PostgreSQL (там есть ix_*_user). См. REPORT.md.
const _USER_INDEX = typeof USER_INDEX !== 'undefined' ? USER_INDEX : true;

const gc = db.getSiblingDB('groups_channels');

function flush(coll, buf) {
  if (buf.length) { coll.insertMany(buf, { ordered: false }); buf.length = 0; }
}

print(`seed mongo: users=${_USERS} groups=${_GROUPS}x${_GSIZE} channels=${_CHANNELS}x${_CSUBS}`);

// Чистый старт — повторный прогон идемпотентен.
['groups', 'group_participants', 'channels', 'channel_subscribers']
  .forEach((c) => gc.getCollection(c).drop());

// Группы (метаданные); _id = строковый id (как у приложения).
let gbuf = [];
for (let g = 0; g < _GROUPS; g++) {
  gbuf.push({ _id: 'bench-group-' + g, name: 'bench-group-' + g,
              ownerId: 'bench-user-' + (g % _USERS), timestamp: new Date() });
  if (gbuf.length >= _BATCH) flush(gc.groups, gbuf);
}
flush(gc.groups, gbuf);

// Участники групп; _id отдаём Mongo (ObjectId → маппится в String id приложения).
let pbuf = [];
for (let g = 0; g < _GROUPS; g++) {
  for (let p = 0; p < _GSIZE; p++) {
    pbuf.push({ groupId: 'bench-group-' + g, userId: 'bench-user-' + ((g * _GSIZE + p) % _USERS) });
    if (pbuf.length >= _BATCH) flush(gc.group_participants, pbuf);
  }
}
flush(gc.group_participants, pbuf);

// Каналы (метаданные)
let cbuf = [];
for (let c = 0; c < _CHANNELS; c++) {
  cbuf.push({ _id: 'bench-channel-' + c, name: 'bench-channel-' + c,
              ownerId: 'bench-user-' + (c % _USERS), channelUrl: 'bench-channel-' + c, timestamp: new Date() });
  if (cbuf.length >= _BATCH) flush(gc.channels, cbuf);
}
flush(gc.channels, cbuf);

// Подписчики каналов
let sbuf = [];
for (let c = 0; c < _CHANNELS; c++) {
  for (let s = 0; s < _CSUBS; s++) {
    sbuf.push({ channelId: 'bench-channel-' + c, userId: 'bench-user-' + ((c * _CSUBS + s) % _USERS) });
    if (sbuf.length >= _BATCH) flush(gc.channel_subscribers, sbuf);
  }
}
flush(gc.channel_subscribers, sbuf);

// Индексы — те же, что объявляет приложение (@HashIndexed + @CompoundIndex unique).
gc.group_participants.createIndex({ groupId: 'hashed' });
gc.group_participants.createIndex({ groupId: 1, userId: 1 }, { unique: true, name: 'uniq_group_user' });
gc.channel_subscribers.createIndex({ channelId: 'hashed' });
gc.channel_subscribers.createIndex({ channelId: 1, userId: 1 }, { unique: true, name: 'uniq_channel_user' });
if (_USER_INDEX) {
  gc.group_participants.createIndex({ userId: 1 });
  gc.channel_subscribers.createIndex({ userId: 1 });
}

print('counts: groups=' + gc.groups.estimatedDocumentCount()
  + ' group_participants=' + gc.group_participants.estimatedDocumentCount()
  + ' channels=' + gc.channels.estimatedDocumentCount()
  + ' channel_subscribers=' + gc.channel_subscribers.estimatedDocumentCount());
print('done');
