package galaxy;

import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.planet.*;
import galaxy.ship.*;

import java.util.List;

public class Fixtures {

	/**
	 * A game with nothing in it but the given ship groups.
	 */
	public static GameContext context(ShipGroups shipGroups) {
		return new GameContext(new GalaxyMap(1000.0), new Races(List.of()), new Planets(List.of()), shipGroups, new Productions());
	}

	/**
	 * A free planet of size 1000 with nobody on it.
	 */
	public static Planet emptyPlanet() {
		return new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));
	}

	/**
	 * A planet of size 1000 with full population and industry, so its effort is 1000.
	 */
	public static Planet developedPlanet(Race owner) {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0), new PopulationOf(1000.0), new IndustryOf(1000.0));
		planet.changeOwner(owner);
		return planet;
	}

	public static ShipType drone() {
		return new ShipType("drone", new Engines(1.0), new Weapons(), new Shields(), new CargoBay());
	}

	public static ShipType droneMk2() {
		return new ShipType("drone", new Engines(1.0), new Weapons(1, 1.0), new Shields(1.0), new CargoBay(1.0));
	}

	public static ShipType flak() {
		return new ShipType("Flak", new Engines(1.00), new Weapons(), new Shields(2.00), new CargoBay());
	}

	public static ShipType fastFlak() {
		return new ShipType("FastFlak", new Engines(1.01), new Weapons(), new Shields(1.01), new CargoBay());
	}

	public static ShipType fighter() {
		return new ShipType("Fighter", new Engines(2.48), new Weapons(1, 1.20), new Shields(1.27), new CargoBay());
	}

	public static ShipType gunship() {
		return new ShipType("Gunship", new Engines(4.00), new Weapons(2, 2.00), new Shields(4.00), new CargoBay());
	}

	public static ShipType destroyer() {
		return new ShipType("Destroyer", new Engines(6.00), new Weapons(3, 4.00), new Shields(4.00), new CargoBay());
	}

	public static ShipType cruiser() {
		return new ShipType("Cruiser", new Engines(16.50), new Weapons(30, 1.50), new Shields(9.75), new CargoBay());
	}

	public static ShipType battleCruiser() {
		return new ShipType("BattleCruiser", new Engines(49.50), new Weapons(25, 3.00), new Shields(9.50), new CargoBay(1.00));
	}

	public static ShipType battleship() {
		return new ShipType("Battleship", new Engines(33.00), new Weapons(3, 25.00), new Shields(16.00), new CargoBay(1.00));
	}

	public static ShipType battleStation() {
		return new ShipType("BattleStation", new Engines(99.00), new Weapons(1, 50.0), new Shields(49.00), new CargoBay());
	}

	public static ShipType orbitalFort() {
		return new ShipType("OrbitalFort", new Engines(0.0), new Weapons(11, 10.0), new Shields(39.00), new CargoBay());
	}

	public static ShipType spaceGun() {
		return new ShipType("SpaceGun", new Engines(0.0), new Weapons(1, 9.90), new Shields(9.90), new CargoBay());
	}

	public static ShipType hauler() {
		return new ShipType("Hauler", new Engines(2.00), new Weapons(), new Shields(), new CargoBay(1.00));
	}

	public static ShipType freighter() {
		return new ShipType("Freighter", new Engines(30.0), new Weapons(), new Shields(9.50), new CargoBay(10.0));
	}

	public static ShipType megaFreighter() {
		return new ShipType("MegaFreighter", new Engines(120.0), new Weapons(), new Shields(38.43), new CargoBay(39.57));
	}

	public static ShipType megaFreighterMk2() {
		return new ShipType("MegaFreighter-Mk2", new Engines(80.0), new Weapons(2, 2.00), new Shields(30.0), new CargoBay(100.0));
	}

	public static ShipType turret9x11() {
		return new ShipType("Turret-9x11", new Engines(99.0), new Weapons(9, 11.0), new Shields(43.0), new CargoBay(1.0));
	}
}
