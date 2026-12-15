-- The battle pass: where a player stands, and what they have taken.
--
-- The season number is part of the key of nothing. It sits in the row, so a player whose
-- stored season is not the one that is running is a player whose season is over, and that is
-- answered the first time anybody looks at them. Nothing sweeps this table at midnight: a
-- server with ten thousand rows must not walk all of them, and a reset that lands while a
-- player is offline has nobody to tell.
--
-- all_time is stored rather than summed. A leaderboard that reads it must not walk a player's
-- whole history to draw one row.
--
-- claimed_free and claimed_premium are the tier numbers a player has taken, written as a
-- comma separated list. A row per claim would be a table of one integer with a three column
-- key, read only ever whole, and a board of fifty tiers is a short line.
CREATE TABLE IF NOT EXISTS {prefix}pass (
  player CHAR(36) NOT NULL,
  pass VARCHAR(48) NOT NULL,
  season BIGINT NOT NULL,
  experience BIGINT NOT NULL,
  all_time BIGINT NOT NULL,
  claimed_free TEXT NOT NULL,
  claimed_premium TEXT NOT NULL,
  PRIMARY KEY (player, pass)
);
-- A booster: whose it is, how much it multiplies by and when it stops.
--
-- The whole server's boosters are held under the same UUID a shared board uses, so one table
-- holds both and nothing has to know which kind it is reading. A booster that has run out is
-- deleted rather than read and ignored, because the table is read on every join.
CREATE TABLE IF NOT EXISTS {prefix}booster (
  player CHAR(36) NOT NULL,
  multiplier DOUBLE PRECISION NOT NULL,
  until BIGINT NOT NULL,
  PRIMARY KEY (player, until)
)
