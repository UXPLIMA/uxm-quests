-- When a quest was paid.
--
-- A catalogue puts a finished quest back on offer after a cooldown, and the cooldown counts
-- from the payment rather than from the moment the board was drawn. Nothing else reads it: a
-- cycle board is redrawn on its own schedule and never asks.
--
-- Zero means it was never paid, which is what every row that already exists holds. A nullable
-- column would say the same thing and would cost every read a null check for a value that has
-- exactly one meaning.
ALTER TABLE {prefix}assignment ADD COLUMN claimed_at BIGINT NOT NULL DEFAULT 0
