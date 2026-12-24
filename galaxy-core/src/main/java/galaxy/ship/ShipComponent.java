package galaxy.ship;

public interface ShipComponent {

	double mass();

	/**
	 * The level this component gets when it is built or upgraded: 0 when the ship doesn't have it.
	 */
	default TechLevel fitted(TechLevel available) {
		return mass() > 0.0 ? available.rounded() : new TechLevel(0.0);
	}

	/**
	 * How much of this component's mass has to be rebuilt to raise it to the new level: the bigger the
	 * step, the closer to all of it. Nothing if the new level isn't higher.
	 */
	default double upgradeMass(TechLevel current, TechLevel target) {
		if (mass() <= 0.0 || target.value() <= current.value()) {
			return 0.0;
		}
		return mass() * (target.value() - current.value()) / target.value();
	}

}
