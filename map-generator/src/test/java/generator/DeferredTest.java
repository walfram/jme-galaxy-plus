package generator;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class DeferredTest {

	private final AtomicInteger calls = new AtomicInteger();

	@Test
	void should_not_calculate_before_first_use() {
		new Deferred<>(calls::incrementAndGet);
		assertEquals(0, calls.get());
	}

	@Test
	void should_calculate_once() {
		Deferred<Object> deferred = new Deferred<>(() -> {
			calls.incrementAndGet();
			return new Object();
		});

		assertSame(deferred.value(), deferred.value());
		assertEquals(1, calls.get());
	}

	@Test
	void should_remember_null() {
		Deferred<Object> deferred = new Deferred<>(() -> {
			calls.incrementAndGet();
			return null;
		});

		assertNull(deferred.value());
		assertNull(deferred.value());
		assertEquals(1, calls.get());
	}

	@Test
	void should_try_again_after_failure() {
		Deferred<String> deferred = new Deferred<>(() -> {
			if (calls.incrementAndGet() == 1) throw new IllegalStateException("first call fails");
			return "ok";
		});

		assertThrows(RuntimeException.class, deferred::value);
		assertEquals("ok", deferred.value());
	}
}
