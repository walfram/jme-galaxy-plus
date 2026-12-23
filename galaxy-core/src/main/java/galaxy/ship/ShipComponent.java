package galaxy.ship;

public interface ShipComponent {

	double mass();

	/**
	 * The level this component gets when it is built or upgraded: 0 when the ship doesn't have it.
	 */
	default TechLevel fitted(TechLevel available) {
		return mass() > 0.0 ? available.rounded() : new TechLevel(0.0);
	}

}
