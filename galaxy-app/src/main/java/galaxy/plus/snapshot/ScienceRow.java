package galaxy.plus.snapshot;

import galaxy.Product;
import galaxy.Production;
import galaxy.Race;
import galaxy.Science;
import galaxy.Tech;
import galaxy.context.GameContext;

import java.util.Locale;

/**
 * A science of the player, with how many of their planets research it.
 */
public record ScienceRow(Science science, int planets) {

	ScienceRow(Science science, Race owner, GameContext game) {
		this(science, (int) game.planets().ownedBy(owner).stream()
				.flatMap(planet -> game.productions().atPlanet(planet).stream())
				.map(Production::product).filter(new Product.LevelsOf(science)::equals).count());
	}

	public String name() {
		return science.name();
	}

	/**
	 * How much of the effort goes into a tech, such as "33.3%".
	 */
	public String share(Tech tech) {
		double all = science.ratios().values().stream().mapToDouble(Double::doubleValue).sum();
		return String.format(Locale.ROOT, "%.1f%%", 100.0 * science.ratios().getOrDefault(tech, 0.0) / all);
	}

	public boolean canBeRemoved() {
		return planets == 0;
	}
}
