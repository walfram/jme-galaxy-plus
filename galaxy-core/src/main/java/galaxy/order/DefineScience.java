package galaxy.order;

import galaxy.*;
import galaxy.context.GameContext;

public final class DefineScience implements Order {
	private final Race race;
	private final Science science;

	public DefineScience(Race race, Science science) {
		this.race = race;
		this.science = science;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		race.sciences().add(science);
	}
}
