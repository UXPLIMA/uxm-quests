-- The boards, the quests on them and what a player has finished.
--
-- The key of every table starts with the player and the group, which is the only way a board
-- is ever read. One index is the whole access plan, and no query of this plugin sorts.
--
-- A position column carries the order the quests were drawn in, because a board is a list and
-- a database gives no order back unless one is asked for. The same holds for the tasks of a
-- quest, where the order is the rule: a sequential quest runs in it.
--
-- Three tables and not one blob. A board is always read whole, so one column of text would
-- work and would be shorter. It would also be unreadable, and an operator who wants to know
-- why a player says their quest is stuck has to be able to look.
--
-- The types are written the way MySQL needs them, with a length on every text column that is
-- part of a key. SQLite gives a column an affinity from the type name and reads all of these,
-- so one file serves both backends and neither one has a spelling of its own to drift from.
--
-- {prefix}board, {prefix}assignment, {prefix}task and {prefix}total are the table names. The prefix is a setting, so
-- two servers can share one database, and the plugin fills them in before this runs.
CREATE TABLE IF NOT EXISTS {prefix}board (
  player CHAR(36) NOT NULL,
  quest_group VARCHAR(48) NOT NULL,
  handed_out_at BIGINT NOT NULL,
  rerolls_used BIGINT NOT NULL,
  set_paid SMALLINT NOT NULL,
  PRIMARY KEY (player, quest_group)
);
CREATE TABLE IF NOT EXISTS {prefix}assignment (
  player CHAR(36) NOT NULL,
  quest_group VARCHAR(48) NOT NULL,
  quest VARCHAR(48) NOT NULL,
  position BIGINT NOT NULL,
  assigned_at BIGINT NOT NULL,
  phase VARCHAR(20) NOT NULL,
  required BIGINT NOT NULL,
  sequential SMALLINT NOT NULL,
  PRIMARY KEY (player, quest_group, quest)
);
CREATE TABLE IF NOT EXISTS {prefix}task (
  player CHAR(36) NOT NULL,
  quest_group VARCHAR(48) NOT NULL,
  quest VARCHAR(48) NOT NULL,
  task VARCHAR(48) NOT NULL,
  position BIGINT NOT NULL,
  done BIGINT NOT NULL,
  needed BIGINT NOT NULL,
  targets TEXT NOT NULL,
  PRIMARY KEY (player, quest_group, quest, task)
);
CREATE TABLE IF NOT EXISTS {prefix}total (
  player CHAR(36) NOT NULL,
  quest_group VARCHAR(48) NOT NULL,
  finished BIGINT NOT NULL,
  PRIMARY KEY (player, quest_group)
)
