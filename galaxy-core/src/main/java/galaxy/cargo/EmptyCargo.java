package galaxy.cargo;

public record EmptyCargo() implements Cargo {
	@Override
	public double quantity() {
		return 0.0;
	}

	@Override
	public Cargo add(Cargo other) {
		return other;
	}
}
