package com.uxplima.quests.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.SplittableRandom;

import com.uxplima.quests.domain.pass.Ladder;
import com.uxplima.quests.domain.pass.PassProgress;
import com.uxplima.quests.domain.reward.Milestone;
import com.uxplima.quests.domain.reward.Milestones;
import com.uxplima.quests.domain.reward.Reward;
import org.junit.jupiter.api.Test;

class PassAndProgressTest {

    private static Ladder.Tier tier(int number, int at) {
        return new Ladder.Tier(
                number, at, new Reward(List.of("free " + number)), new Reward(List.of("premium " + number)));
    }

    private final Ladder ladder = new Ladder(List.of(tier(1, 0), tier(2, 100), tier(3, 250)));

    @Test
    void theLadderReachesTheHighestTierPaidFor() {
        assertThat(ladder.reachedWith(99)).isEqualTo(1);
        assertThat(ladder.reachedWith(100)).isEqualTo(2);
        assertThat(ladder.reachedWith(10_000)).isEqualTo(3);
        assertThat(ladder.nextAt(2)).contains(250);
        assertThat(ladder.nextAt(3)).isEmpty();
        assertThat(ladder.tier(2).orElseThrow().on(true)).isEqualTo(new Reward(List.of("premium 2")));
    }

    @Test
    void aLadderMustClimb() {
        assertThatThrownBy(() -> new Ladder(List.of(tier(2, 0), tier(1, 10))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Ladder(List.of(tier(1, 50), tier(2, 10))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aNewSeasonKeepsOnlyTheAllTimeTotal() {
        PassProgress progress =
                PassProgress.fresh(new QuestId("summer"), 1).plus(120).claim(2, false);

        assertThat(progress.reached(ladder)).isEqualTo(2);
        assertThat(progress.claimed(2, false)).isTrue();
        assertThat(progress.claimed(2, true)).isFalse();
        PassProgress next = progress.inSeason(2);
        assertThat(next.experience()).isZero();
        assertThat(next.allTime()).isEqualTo(120);
        assertThat(next.claimed(2, false)).isFalse();
        assertThat(progress.inSeason(1)).isSameAs(progress);
        assertThat(progress.plus(-5)).isSameAs(progress);
    }

    @Test
    void taskProgressNeverGoesBelowZero() {
        TaskProgress progress = TaskProgress.none(10).plus(4);

        assertThat(progress.remaining()).isEqualTo(6);
        assertThat(progress.share()).isEqualTo(0.4);
        assertThat(progress.plus(-99).done()).isZero();
        assertThat(progress.plus(20).complete()).isTrue();
        assertThat(progress.plus(20).share()).isEqualTo(1.0);
    }

    @Test
    void milestonesPayEachOneCrossed() {
        Milestones milestones = new Milestones(List.of(
                new Milestone(10, new Reward(List.of("give %player% diamond {1-1}"))),
                new Milestone(5, new Reward(List.of("five")))));

        assertThat(milestones.reached(0, 9)).extracting(Milestone::at).containsExactly(5);
        assertThat(milestones.reached(5, 10)).extracting(Milestone::at).containsExactly(10);
        assertThat(milestones.pay(0, 20, new SplittableRandom(1))).containsExactly("five", "give %player% diamond 1");
        assertThatThrownBy(() ->
                        new Milestones(List.of(new Milestone(5, Reward.nothing()), new Milestone(5, Reward.nothing()))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aRewardDrawsEachSpanOnceForEveryLine() {
        Reward reward = new Reward(List.of("give %player% coal {2-6}", "say got {2-6} coal"));

        List<String> paid = reward.resolve(new SplittableRandom(4));
        String count = paid.get(0).substring("give %player% coal ".length());
        assertThat(Integer.parseInt(count)).isBetween(2, 6);
        assertThat(paid.get(1)).isEqualTo("say got " + count + " coal");
    }

    @Test
    void anAmountRangeDrawsInsideItself() {
        AmountRange range = new AmountRange(3, 5);

        for (int seed = 0; seed < 50; seed++) {
            assertThat(range.draw(new SplittableRandom(seed))).isBetween(3, 5);
        }
        assertThat(AmountRange.exactly(4).draw(new SplittableRandom(1))).isEqualTo(4);
        assertThatThrownBy(() -> new AmountRange(0, 5)).isInstanceOf(IllegalArgumentException.class);
    }
}
