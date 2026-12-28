package galaxy.production;

import galaxy.Planet;
import galaxy.Product;
import galaxy.Production;
import galaxy.context.ShipGroups;

/**
 * Sets up a planet's industry for a product. The production starts only when it is given to the planet, as with
 * {@link galaxy.order.StartProduction}.
 */
public final class PlanetFactory {
	private final Planet planet;
	private final ShipGroups shipGroups;

	/**
	 * @param shipGroups which the ships built here will join
	 */
	public PlanetFactory(Planet planet, ShipGroups shipGroups) {
		this.planet = planet;
		this.shipGroups = shipGroups;
	}

	public Production productionOf(Product product) {
		return switch (product) {
			case Product.CapitalGoods capital -> new CapitalProduction(planet);
			case Product.RawMaterials materials -> new MaterialsProduction(planet);
			case Product.TechLevelsOf research -> new ResearchTechProduction(planet, research.tech());
			case Product.LevelsOf research -> new ResearchScienceProduction(planet, research.science());
			case Product.ShipsOf ships -> new ShipGroupBuildProduction(planet, ships.type(), shipGroups);
		};
	}
}
