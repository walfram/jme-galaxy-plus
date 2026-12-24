package galaxy.battle;

import galaxy.Race;
import galaxy.battle.report.ShotResult;
import galaxy.ship.ShipGroup;

import java.util.random.RandomGenerator;

/**
 * A ship group in battle, with the number of its ships still alive. Port of OpenGS's
 * {@code objects.battle.BattleGroup}.
 */
public final class BattleGroup {
	/** Offence of a group whose attack is 0: it can't hurt anything. */
	static final double MIN_OFFENCE = -200.0;
	/** Defence of a group whose defence is 0: anything that can fire destroys it. */
	static final double MIN_DEFENCE = -100.0;

	private final int index;
	private final ShipGroup group;
	private final double offence;
	private final double defence;
	private int left;

	public BattleGroup(int index, ShipGroup group) {
		this.index = index;
		this.group = group;
		this.left = group.groupSize();
		double attack = group.attackValue();
		double shields = group.defenceValue();
		// "not greater than 0" also catches NaN, e.g. a weightless ship with no shields
		this.offence = attack > 0.0 ? new NormalizedOffence(group).value() : MIN_OFFENCE;
		this.defence = shields > 0.0 ? new NormalizedDefence(group).value() : MIN_DEFENCE;
	}

	/**
	 * Position of this group in the battle report.
	 */
	public int index() {
		return index;
	}

	public ShipGroup group() {
		return group;
	}

	public Race owner() {
		return group.owner();
	}

	/**
	 * Shots per ship per round.
	 */
	public int guns() {
		return group.type().weapons().guns();
	}

	public double offence() {
		return offence;
	}

	public double defence() {
		return defence;
	}

	public int left() {
		return left;
	}

	void loseShip() {
		left--;
	}

	/**
	 * Whether this group has guns, however weak.
	 */
	boolean armed() {
		return guns() > 0;
	}

	/**
	 * Whether a shot at the target has any chance of destroying it.
	 */
	boolean canHurt(BattleGroup target) {
		return target.defence < offence + 1.0;
	}

	public ShotResult fire(BattleGroup target, RandomGenerator random) {
		double excess = offence - target.defence;
		if (excess <= -1.0) {
			return ShotResult.ALWAYS_SHIELDS;
		}
		if (excess >= 1.0) {
			return ShotResult.DESTROYED;
		}
		if (excess > 2.0 * random.nextDouble() - 1.0) {
			return ShotResult.DESTROYED;
		}
		return ShotResult.SHIELDS;
	}

	@Override
	public String toString() {
		return "%s:%s#%d(left=%d, offence=%.3f, defence=%.3f)".formatted(
				group.owner().raceId().value(), group.type().name(), index, left, offence, defence);
	}
}
