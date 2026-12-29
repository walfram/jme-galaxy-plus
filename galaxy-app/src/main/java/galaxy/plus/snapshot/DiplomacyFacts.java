package galaxy.plus.snapshot;

import galaxy.race.RaceId;

import java.util.List;
import java.util.Optional;

/**
 * What the player can decide about the races in the game.
 *
 * @param player    the race of the player, which may have left the game
 * @param canDecide whether the player can give orders
 */
public record DiplomacyFacts(List<RaceSnapshot> races, RaceId player, boolean canDecide) {

	public DiplomacyFacts {
		races = List.copyOf(races);
	}

	public DiplomacyFacts(GalaxySnapshot galaxy) {
		this(galaxy.standings(), galaxy.player(), galaxy.takesOrders());
	}

	/**
	 * Empty if it has left the game.
	 */
	public Optional<RaceSnapshot> race(RaceId id) {
		return races.stream().filter(race -> race.id().equals(id)).findFirst();
	}

	/**
	 * Who gets the player's votes, and what that means. Empty if the player has none to give.
	 */
	public String vote() {
		return races.stream().filter(RaceSnapshot::isVotedFor).map(RaceSnapshot::id).findFirst()
				.map(chosen -> chosen.equals(player)
						? "Your votes are your own. You win with more than two thirds of all votes."
						: "Your votes go to %s. You can only win if its votes come back to you, from %s itself or through others. Together you then need more than two thirds of all votes."
						.formatted(chosen.value(), chosen.value()))
				.orElse("");
	}

	/**
	 * What the player should know about a race.
	 *
	 * @param chosen empty if the player hasn't chosen one
	 */
	public String advice(Optional<RaceSnapshot> chosen) {
		return chosen.map(race -> race.policy()
						.map(policy -> "%s %s decides by itself how it treats you.".formatted(policy.effectOn(race.id()), race.id().value()))
						.orElse(race.id().equals(player) ? "This is your race." : ""))
				.orElse(canDecide ? "Click on a race to decide about it." : "");
	}

	public boolean canDeclare(Policy policy, Optional<RaceSnapshot> chosen) {
		return canDecide && chosen.flatMap(RaceSnapshot::policy).filter(now -> now != policy).isPresent();
	}

	public boolean canVoteFor(Optional<RaceSnapshot> chosen) {
		return canDecide && chosen.filter(race -> !race.isVotedFor()).isPresent();
	}
}
