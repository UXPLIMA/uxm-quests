-- Who did how much of a shared quest.
--
-- The key is the group, the quest and the player, which is the only way it is read: a quest
-- that finishes asks who worked on it, and a player who works asks for nothing. There is no
-- index on the player alone, because nothing reads it that way.
CREATE TABLE IF NOT EXISTS {prefix}contribution (
  quest_group VARCHAR(48) NOT NULL,
  quest VARCHAR(48) NOT NULL,
  player CHAR(36) NOT NULL,
  amount BIGINT NOT NULL,
  PRIMARY KEY (quest_group, quest, player)
)
