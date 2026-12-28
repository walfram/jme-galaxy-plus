package galaxy.plus.snapshot;

import galaxy.Product;
import galaxy.Production;

import java.util.Locale;

/**
 * What a planet makes, or could make, in the next turn.
 *
 * @param amount units of goods, levels of a tech, or ships. A part of a ship is finished in a later turn.
 */
public record PlanetOutput(Product product, double amount) {

	public PlanetOutput(Production production) {
		this(production.product(), production.product() instanceof Product.ShipsOf ships
				? production.expected() / ships.type().mass()
				: production.expected());
	}

	public String name() {
		return switch (product) {
			case Product.CapitalGoods capital -> "Capital";
			case Product.RawMaterials materials -> "Materials";
			case Product.TechLevelsOf research -> "Research " + research.tech().name().toLowerCase(Locale.ROOT);
			case Product.LevelsOf research -> "Research " + research.science().name();
			case Product.ShipsOf ships -> ships.type().name();
		};
	}

	/**
	 * With the amount, such as "Capital: +19.80" or "Drone: 9.90 ships".
	 */
	public String text() {
		return "%s: %s".formatted(name(), product instanceof Product.ShipsOf
				// rounded down, because an almost finished ship isn't there yet
				? new Amount(Math.floor(amount * 100.0) / 100.0).text() + " ships"
				: "+" + new Amount(amount).text());
	}
}
