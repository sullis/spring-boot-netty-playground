CREATE KEYSPACE IF NOT EXISTS playground
    WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1};

CREATE TABLE IF NOT EXISTS playground.greetings (
    id uuid PRIMARY KEY,
    message text
);

-- One partition per channel; rows inside a partition are sorted by the UUIDv7 id,
-- newest first, so "latest messages in a channel" is a single partition read.
CREATE TABLE IF NOT EXISTS playground.channel_messages (
    channel text,
    id uuid,
    message text,
    PRIMARY KEY ((channel), id)
) WITH CLUSTERING ORDER BY (id DESC);
