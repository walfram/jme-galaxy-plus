package galaxy.plus.snapshot.ships;

import java.util.Collection;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * A name with the first number that isn't used yet, such as "Fleet 2".
 */
record FreeName(String word, Set<String> used) {

	FreeName(String word, Collection<String> used) {
		this(word, Set.copyOf(used));
	}

	String value() {
		// one more than there are used ones, so one of them is free
		return IntStream.rangeClosed(1, used.size() + 1).mapToObj(number -> word + " " + number)
				.filter(name -> !used.contains(name)).findFirst().orElseThrow();
	}
}
