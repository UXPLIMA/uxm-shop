-- The retention sweep read every row of the log to find the old ones.
--
-- DELETE FROM {prefix}trade WHERE at_ms < ? is what keeps the log from growing for ever. The two
-- keys on that table lead with a player and with a counterparty, so neither answers a question
-- about time alone, and the log is the one table here that grows with every trade on the server.
--
-- The sweep is the reader this is for. The owner's own page sorts by time as well, and it is left
-- as it is: it reads one counterparty's rows, which is a short list on any server where a person
-- rather than a market owns the shop.
CREATE INDEX {prefix}trade_at ON {prefix}trade (at_ms);
