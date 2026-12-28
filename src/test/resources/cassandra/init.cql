CREATE KEYSPACE IF NOT EXISTS playground
    WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1};

CREATE TABLE IF NOT EXISTS playground.greetings (
    id uuid PRIMARY KEY,
    message text
);
