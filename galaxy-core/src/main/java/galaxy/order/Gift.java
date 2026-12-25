package galaxy.order;

import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.SendingRange;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;

/**
 * Hands ship groups over to another race. They change owner at once, but the new owner can't redirect a
 * launched group before the turn runs. Port of OpenGS's {@code GiftShips}.
 */
final class Gift {
	private final Race giver;
	private final Race recipient;

	Gift(Race giver, Race recipient) {
		this.giver = giver;
		this.recipient = recipient;
	}

	void requirePossible(GameContext context) {
		if (giver.equals(recipient)) {
			throw new IllegalArgumentException("Race %s can't give ships to itself".formatted(giver.raceId().value()));
		}
		if (!context.races().playing().contains(recipient)) {
			throw new IllegalStateException("Race %s isn't in the game, nobody can give it ships".formatted(recipient.raceId().value()));
		}
	}

	/**
	 * @return the group that takes the place of the given one
	 */
	ShipGroup handOver(ShipGroup group, GameContext context) {
		ShipGroups shipGroups = context.shipGroups();
		ShipGroup gift = group.givenTo(recipient, recipient.shipTypes().adopt(group.type()));
		shipGroups.replace(group, gift);

		// given away before in this turn: goes by the range of the latest owner
		if (shipGroups.transferring().stream().anyMatch(state -> state.group().equals(gift))) {
			shipGroups.completeTransfer(gift);
		}
		shipGroups.launched().stream()
				.filter(state -> state.group().equals(gift))
				.forEach(state -> {
					if (new SendingRange(recipient, context.planets(), context.map()).covers(state.destination())) {
						shipGroups.transfer(gift);
					} else {
						shipGroups.cancelLaunch(gift);
					}
				});
		return gift;
	}
}
