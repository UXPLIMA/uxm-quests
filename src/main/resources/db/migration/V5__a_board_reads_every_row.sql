-- The pass board read every pass row of every player.
--
-- It asks WHERE pass = ? AND season = ? AND experience > 0 ORDER BY experience DESC LIMIT n, and
-- the key on that table is (player, pass): it answers what one player holds, and a filter on the
-- pass alone is not a prefix of it. So the database read every row of every player and sorted the
-- lot to hand back ten. The window is opened now and then; the leaderboard hologram asks the same
-- question on a timer, which is what makes this worth an index rather than a note.
--
-- Two boards and two indexes. A season's standing is ordered by experience, the all time board by
-- all_time, and pass leads both because it is the equality the query always carries.
CREATE INDEX {prefix}pass_board ON {prefix}pass (pass, season, experience);
CREATE INDEX {prefix}pass_all_time ON {prefix}pass (pass, all_time);
