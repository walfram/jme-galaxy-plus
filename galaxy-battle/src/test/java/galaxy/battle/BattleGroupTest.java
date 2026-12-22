package galaxy.battle;

import galaxy.battle.report.ShotResult;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class BattleGroupTest {

	@Test
	void should_wrap_ship_group_as_battle_group() {
		BattleGroup battleGroup = new BattleGroup(0, group(100.0, 100.0));

		assertEquals(3.3219280948873626, battleGroup.offence());
		assertEquals(3.3219280948873626, battleGroup.defence());
	}

	@Test
	void zero_attack_and_defence_get_the_opengs_minimums() {
		BattleGroup battleGroup = new BattleGroup(0, group(0.0, Double.NaN));

		assertEquals(BattleGroup.MIN_OFFENCE, battleGroup.offence());
		assertEquals(BattleGroup.MIN_DEFENCE, battleGroup.defence());
	}

	@Test
	void attack_far_above_defence_always_destroys() {
		// offence 2, defence 0: excess 2
		BattleGroup attacker = new BattleGroup(0, group(16.0, 1.0));
		BattleGroup target = new BattleGroup(1, group(1.0, 1.0));

		assertEquals(ShotResult.DESTROYED, attacker.fire(target, rolls(0.999)));
	}

	@Test
	void attack_far_below_defence_never_gets_through() {
		// offence 0, defence 2: excess -2
		BattleGroup attacker = new BattleGroup(0, group(1.0, 1.0));
		BattleGroup target = new BattleGroup(1, group(1.0, 16.0));

		assertEquals(ShotResult.ALWAYS_SHIELDS, attacker.fire(target, rolls(0.0)));
	}

	@Test
	void close_attack_depends_on_the_roll() {
		// offence 1, defence 1: excess 0, destroyed when 0 > 2 * roll - 1
		BattleGroup attacker = new BattleGroup(0, group(4.0, 4.0));
		BattleGroup target = new BattleGroup(1, group(4.0, 4.0));

		assertEquals(ShotResult.DESTROYED, attacker.fire(target, rolls(0.1)));
		assertEquals(ShotResult.SHIELDS, attacker.fire(target, rolls(0.9)));
	}

	private static ShipGroup group(double attack, double defence) {
		ShipGroup group = mock(ShipGroup.class);
		when(group.attackValue()).thenReturn(attack);
		when(group.defenceValue()).thenReturn(defence);
		return group;
	}

	private static RandomGenerator rolls(double value) {
		return new RandomGenerator() {
			@Override
			public long nextLong() {
				throw new UnsupportedOperationException();
			}

			@Override
			public double nextDouble() {
				return value;
			}
		};
	}
}
