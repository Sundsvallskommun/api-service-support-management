-- -----------------------------------------------------------------------------------------------
-- Turns PURGE-NAMESPACE into a namespace that runs a process, on top of testdata-it.sql and
-- testdata-it-purge.sql, so that a run has a process to tell of every errand it removes.
--
-- Kept apart from testdata-it-purge.sql: a process consumer on the namespace would give every other
-- purge test outbox rows to account for.
-- -----------------------------------------------------------------------------------------------

INSERT INTO namespace_config_value(namespace_config_id, `key`, `value`, `type`)
VALUES (81, 'PROCESS_CONSUMER', 'pw-alkt', 'STRING');
