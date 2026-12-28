package galaxy.plus.widgets;

import com.simsilica.lemur.HAlignment;

import java.util.function.Function;

/**
 * One column of a {@link TableList}.
 *
 * @param text what a line has in this column
 */
public record TableColumn<T>(String title, float width, HAlignment alignment, Function<T, String> text) {
}
