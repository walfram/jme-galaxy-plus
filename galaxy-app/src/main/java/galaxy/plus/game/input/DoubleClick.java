package galaxy.plus.game.input;

import com.jme3.math.Vector2f;

import java.util.Optional;

/**
 * Tells whether a click is the second of two quick ones at the same place.
 */
public final class DoubleClick {
	private static final float SECONDS = 0.4f;
	private static final float REACH_PIXELS = 4f;

	private Optional<Click> first = Optional.empty();

	/**
	 * Notes a click. A third one starts anew.
	 *
	 * @param now in seconds
	 */
	public boolean completedBy(Vector2f point, float now) {
		boolean second = isAwaited(point, now);
		first = second ? Optional.empty() : Optional.of(new Click(point, now));
		return second;
	}

	/**
	 * Whether a click here and now would be the second one.
	 */
	public boolean isAwaited(Vector2f point, float now) {
		return first.filter(click -> click.isCloseTo(point, now)).isPresent();
	}

	/**
	 * Forgets the first click if the mouse leaves its place, even if it comes back in time.
	 */
	public void move(Vector2f point) {
		first = first.filter(click -> click.isNear(point));
	}

	public void forget() {
		first = Optional.empty();
	}

	private record Click(Vector2f point, float time) {
		boolean isCloseTo(Vector2f other, float now) {
			return now - time <= SECONDS && isNear(other);
		}

		boolean isNear(Vector2f other) {
			return point.distance(other) <= REACH_PIXELS;
		}
	}
}
