-- Заполнение PostgreSQL-хранилища groups-channels тестовыми данными (~10M строк-связей).
-- Генерация целиком на стороне сервера (generate_series + bulk INSERT) — без round-trip'ов,
-- самый быстрый способ. Параметры приходят через psql -v (см. seed.sh):
--   :groups :gsize :channels :csubs :users
--
-- Предусловие: схема groups_channels уже создана Liquibase (сервис хоть раз поднимался
-- с профилем postgres). Скрипт сам очищает таблицы — повторный прогон идемпотентен.
\set ON_ERROR_STOP on
\timing on

TRUNCATE chat_groups, group_participants, channels, channel_subscribers;

-- Группы (метаданные)
INSERT INTO chat_groups (id, name, owner_id, created_at)
SELECT 'bench-group-' || g,
       'bench-group-' || g,
       'bench-user-' || (g % :users),
       now()
FROM generate_series(0, :groups - 1) AS g;

-- Участники групп: :gsize на группу. Пользователи переиспользуются между группами
-- (user_id = (g*:gsize + p) mod :users) — внутри группы уникальны, между группами
-- один пользователь попадает в несколько групп (нагружает «домашнюю страницу»).
INSERT INTO group_participants (id, group_id, user_id)
SELECT gen_random_uuid()::text,
       'bench-group-' || g,
       'bench-user-' || ((g::bigint * :gsize + p) % :users)
FROM generate_series(0, :groups - 1) AS g
CROSS JOIN generate_series(0, :gsize - 1) AS p;

-- Каналы (метаданные)
INSERT INTO channels (id, name, owner_id, channel_url, created_at)
SELECT 'bench-channel-' || c,
       'bench-channel-' || c,
       'bench-user-' || (c % :users),
       'bench-channel-' || c,
       now()
FROM generate_series(0, :channels - 1) AS c;

-- Подписчики каналов: :csubs на канал.
INSERT INTO channel_subscribers (id, channel_id, user_id)
SELECT gen_random_uuid()::text,
       'bench-channel-' || c,
       'bench-user-' || ((c::bigint * :csubs + s) % :users)
FROM generate_series(0, :channels - 1) AS c
CROSS JOIN generate_series(0, :csubs - 1) AS s;

-- Свежая статистика планировщику (иначе первые запросы идут по устаревшим оценкам).
ANALYZE chat_groups;
ANALYZE group_participants;
ANALYZE channels;
ANALYZE channel_subscribers;

SELECT 'chat_groups'         AS table, count(*) FROM chat_groups
UNION ALL SELECT 'group_participants',    count(*) FROM group_participants
UNION ALL SELECT 'channels',              count(*) FROM channels
UNION ALL SELECT 'channel_subscribers',   count(*) FROM channel_subscribers;
