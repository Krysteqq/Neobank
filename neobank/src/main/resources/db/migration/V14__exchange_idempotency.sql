ALTER TABLE exchanges ADD COLUMN idempotency_key VARCHAR(100);
CREATE UNIQUE INDEX uq_exchanges_user_idempotency ON exchanges (user_id, idempotency_key);