package galaxy.plus.snapshot;

import galaxy.Product;
import galaxy.Production;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.state.ShipGroupState;

import java.util.List;

/**
 * A ship design of a player, and what it is used for at one moment.
 *
 * @param ships   of this design, wherever they are
 * @param planets that build it now
 */
public record ShipDesign(ShipType type, int ships, int planets) {

	public ShipDesign(ShipType type, Race owner, GameContext game) {
		this(
				type,
				game.shipGroups().all().stream().map(ShipGroupState::group)
						.filter(group -> group.owner().equals(owner) && group.type().equals(type))
						.mapToInt(ShipGroup::groupSize).sum(),
				(int) game.planets().ownedBy(owner).stream().map(game.productions()::atPlanet)
						.filter(production -> production.map(Production::product).filter(new Product.ShipsOf(type)::equals).isPresent())
						.count()
		);
	}

	/**
	 * One line about the design, such as "Drone" or "Drone: 5 ships".
	 */
	public String text() {
		return switch (ships) {
			case 0 -> type.name();
			case 1 -> type.name() + ": 1 ship";
			default -> "%s: %d ships".formatted(type.name(), ships);
		};
	}

	/**
	 * Whether nobody needs it any more.
	 */
	public boolean canBeRemoved() {
		return ships == 0 && planets == 0;
	}

	/**
	 * A planet knows by its name what it builds, so the name stays until it builds something else.
	 */
	public boolean canBeRenamed() {
		return planets == 0;
	}

	public List<Fact> lines() {
		return List.of(
				size("Engines", type.engines().size()),
				new Fact("Guns", String.valueOf(type.weapons().guns())),
				size("Caliber", type.weapons().caliber()),
				size("Shields", type.shields().size()),
				size("Cargo bay", type.cargoBay().size()),
				new Fact("Ships", String.valueOf(ships)),
				new Fact("Planets building it", String.valueOf(planets))
		);
	}

	private Fact size(String name, double value) {
		return new Fact(name, new Amount(value).text());
	}
}
