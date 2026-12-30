package galaxy.plus.snapshot;

import galaxy.race.RaceId;
import galaxy.victory.RequiredShare;

import java.util.List;
import java.util.Optional;

/**
 * What the player can decide about the races in the game.
 *
 * @param player      the race of the player, which may have left the game
 * @param shareNeeded the share of all votes needed to win, or empty if nobody can win
 * @param canDecide   whether the player can give orders
 */
public record DiplomacyFacts(List<RaceSnapshot> races, RaceId player, Optional<RequiredShare> shareNeeded, boolean canDecide) {

	public DiplomacyFacts {
		races = List.copyOf(races);
	}

	public DiplomacyFacts(GalaxySnapshot galaxy) {
		this(galaxy.standings(), galaxy.player(), galaxy.shareNeeded(), galaxy.takesOrders());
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
						? "Your votes are your own." + toWin(" You win with")
						: "Your votes go to %s.".formatted(chosen.value())
						+ toWin(" You can only win if its votes come back to you, from %s itself or through others. Together you then need".formatted(chosen.value())))
				.orElse("");
	}

	/**
	 * Nothing if nobody can win.
	 *
	 * @param how the start of the sentence that ends with the share
	 */
	private String toWin(String how) {
		return shareNeeded.map(share -> "%s more than %s of all votes.".formatted(how, new Percent(share.value()).text())).orElse("");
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
