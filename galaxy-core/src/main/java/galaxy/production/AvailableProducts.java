package galaxy.production;

import galaxy.Product;
import galaxy.Race;
import galaxy.Tech;

import java.util.List;
import java.util.stream.Stream;

/**
 * Everything the planets of a race can make: what is open to every race, and the ship types and sciences this one has
 * defined.
 */
public final class AvailableProducts {
	private final Race race;

	public AvailableProducts(Race race) {
		this.race = race;
	}

	public List<Product> all() {
		return Stream.of(
				Stream.of(new Product.CapitalGoods(), new Product.RawMaterials()),
				Stream.of(Tech.values()).map(Product.TechLevelsOf::new),
				race.sciences().all().stream().map(Product.LevelsOf::new),
				race.shipTypes().all().stream().map(Product.ShipsOf::new)
		).<Product>flatMap(products -> products).toList();
	}
}
