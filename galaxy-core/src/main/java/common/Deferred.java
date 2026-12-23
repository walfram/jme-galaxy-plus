package common;

import java.util.concurrent.Callable;

/**
 * Runs an expensive calculation on first use and remembers its result.
 * If the calculation fails, the next call tries again.
 */
public final class Deferred<T> {
	private final Callable<T> callable;

	private boolean calculated;
	private T value;

	public Deferred(Callable<T> callable) {
		this.callable = callable;
	}

	public synchronized T value() {
		if (!calculated) {
			try {
				value = callable.call();
			} catch (Exception e) {
				throw new RuntimeException(e);
			}
			calculated = true;
		}

		return value;
	}
}
