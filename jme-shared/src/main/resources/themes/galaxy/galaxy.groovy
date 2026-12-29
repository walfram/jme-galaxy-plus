package themes.galaxy

import com.jme3.material.RenderState.BlendMode
import com.jme3.math.ColorRGBA
import com.simsilica.lemur.Button
import com.simsilica.lemur.Button.ButtonAction
import com.simsilica.lemur.Command
import com.simsilica.lemur.HAlignment
import com.simsilica.lemur.Insets3f
import com.simsilica.lemur.VAlignment
import com.simsilica.lemur.component.ColoredComponent
import com.simsilica.lemur.component.IconComponent
import com.simsilica.lemur.component.QuadBackgroundComponent
import com.simsilica.lemur.component.TbtQuadBackgroundComponent

// Defines two styles, "galaxy-dark" and "galaxy-light", with the same rules and different colours.
// Kenney's images are light grey, so the colours below are tints: white leaves an image as it is.
def palettes = [
        [
                style      : "galaxy-dark",
                window     : color(0.20, 0.27, 0.38, 0.96),
                raised     : color(0.34, 0.47, 0.64, 1),
                inset      : color(0.10, 0.14, 0.21, 1),
                accent     : color(0.13, 0.55, 0.78, 1),
                selection  : color(0.10, 0.36, 0.55, 1),
                blend      : BlendMode.Additive,
                normalText : color(0.87, 0.92, 0.97, 1),
                dimText    : color(0.66, 0.75, 0.84, 1),
                activeText : color(0.50, 0.86, 1.00, 1),
                titleText  : color(1, 1, 1, 1),
                hovered    : 1.3f,
                pressed    : 0.7f,
                disabled   : 0.4f
        ],
        [
                style      : "galaxy-light",
                window     : color(1, 1, 1, 1),
                raised     : color(0.80, 0.88, 0.98, 1),
                inset      : color(0.93, 0.94, 0.96, 1),
                accent     : color(0.08, 0.42, 0.62, 1),
                selection  : color(0.62, 0.84, 1.00, 1),
                blend      : BlendMode.Modulate,
                normalText : color(0.02, 0.04, 0.09, 1),
                dimText    : color(0.20, 0.24, 0.32, 1),
                activeText : color(0.00, 0.22, 0.48, 1),
                titleText  : color(1, 1, 1, 1),
                hovered    : 0.9f,
                pressed    : 0.75f,
                disabled   : 0.6f
        ]
]

def images = "kenney-nl-space-pack-ui"

// An image cut into 3x3 parts at x1, y1, x2, y2, measured from the lower left corner.
def stretched = { String image, List cuts, ColorRGBA tint, Number xMargin, Number yMargin ->
    def result = TbtQuadBackgroundComponent.create(
            texture(name: "$images/$image".toString(), generateMips: false),
            1f, cuts[0], cuts[1], cuts[2], cuts[3], 1f, false)
    result.setColor(tint)
    result.setMargin(xMargin.floatValue(), yMargin.floatValue())
    return result
}

def panel = { ColorRGBA tint, Number xMargin, Number yMargin ->
    stretched("panel_glass.png", [6, 6, 58, 58], tint, xMargin, yMargin)
}

def windowPanel = { ColorRGBA tint ->
    stretched("panel_glass_screws.png", [12, 12, 52, 52], tint, 14, 14)
}

// The middle piece of a bar has no left and right edge, so it is drawn correctly at any width, even near 0%.
def bar = { String colour ->
    stretched("$colour/bar_square_small_m.png".toString(), [0, 4, 16, 12], ColorRGBA.White.clone(), 0, 0)
}

def light = { String image, ColorRGBA tint ->
    def result = new IconComponent("$images/$image".toString(), 1f, 4, 0, 1f, false)
    result.setColor(tint)
    return result
}

// Changes the tint of whatever background the button has, so variants keep their own look.
class TintWhenUsed implements Command<Button> {
    private final Map<Button, ColorRGBA> originals = new WeakHashMap<>()
    private final float hovered
    private final float pressed

    TintWhenUsed(float hovered, float pressed) {
        this.hovered = hovered
        this.pressed = pressed
    }

    void execute(Button button) {
        def shown = button.getBackground()
        if (!(shown instanceof ColoredComponent)) {
            return
        }
        if (button.isPressed()) {
            tint(button, shown, pressed)
        } else if (button.isHighlightOn()) {
            tint(button, shown, hovered)
        } else if (originals.containsKey(button)) {
            shown.setColor(originals.remove(button))
        }
    }

    private void tint(Button button, ColoredComponent shown, float strength) {
        if (!originals.containsKey(button)) {
            originals.put(button, (shown.getColor() ?: ColorRGBA.White).clone())
        }
        ColorRGBA original = originals.get(button)
        shown.setColor(new ColorRGBA(
                (float) (original.r * strength), (float) (original.g * strength), (float) (original.b * strength), original.a))
    }
}

class FadeWhenDisabled implements Command<Button> {
    private final float faded

    FadeWhenDisabled(float faded) {
        this.faded = faded
    }

    void execute(Button button) {
        button.setAlpha(button.isEnabled() ? 1f : faded)
    }
}

// Clicks again and again while the mouse button is held.
class RepeatWhenHeld implements Command<Button> {
    private static final long DELAY = 500
    private static final long INTERVAL = 125
    private long nextClick = 0

    void execute(Button button) {
        long now = System.currentTimeMillis()
        if (!button.isPressed() || !button.isHighlightOn()) {
            nextClick = now + DELAY
        } else if (now >= nextClick) {
            nextClick = now + INTERVAL
            button.click()
        }
    }
}

palettes.each { p ->
    def tintWhenUsed = new TintWhenUsed(p.hovered, p.pressed)
    def fadeWhenDisabled = new FadeWhenDisabled(p.disabled)
    def usualCommands = [
            (ButtonAction.Down)        : [tintWhenUsed],
            (ButtonAction.Up)          : [tintWhenUsed],
            (ButtonAction.HighlightOn) : [tintWhenUsed],
            (ButtonAction.HighlightOff): [tintWhenUsed],
            (ButtonAction.Enabled)     : [fadeWhenDisabled],
            (ButtonAction.Disabled)    : [fadeWhenDisabled]
    ]
    // Lemur adds these to the usual commands, because the attribute is a map
    def repeatCommands = [(ButtonAction.Hover): [new RepeatWhenHeld()]]

    selector(p.style) {
        fontSize = 16
        color = p.normalText
    }

    // Containers. A plain one is only for layout and has no look of its own.

    selector("container", p.style) {
        background = null
    }

    selector("window.container", p.style) {
        background = windowPanel(p.window)
    }

    // Along an edge of the program's window
    selector("bar.container", p.style) {
        background = panel(p.window, 8, 4)
    }

    selector("inset.container", p.style) {
        background = panel(p.inset, 10, 8)
        insets = new Insets3f(4, 2, 4, 2)
    }

    // Text

    selector("label", p.style) {
        insets = new Insets3f(2, 2, 2, 2)
        color = p.normalText
        textVAlignment = VAlignment.Center
    }

    selector("dim.label", p.style) {
        color = p.dimText
    }

    ["title", "title.label"].each { id ->
        selector(id, p.style) {
            background = panel(p.accent, 10, 5)
            insets = new Insets3f(0, 0, 6, 0)
            color = p.titleText
            fontSize = 18
            textVAlignment = VAlignment.Center
        }
    }

    selector("textField", p.style) {
        background = panel(p.inset, 8, 5)
        insets = new Insets3f(2, 2, 2, 2)
        color = p.normalText
    }

    // Buttons

    ["button", "rollup.title"].each { id ->
        selector(id, p.style) {
            background = panel(p.raised, 12, 5)
            insets = new Insets3f(2, 2, 2, 2)
            color = p.normalText
            highlightColor = p.normalText
            focusColor = p.activeText
            shadowColor = null
            textHAlignment = HAlignment.Center
            textVAlignment = VAlignment.Center
            buttonCommands = usualCommands
        }
    }

    // One of several below each other
    selector("menu.button", p.style) {
        background = panel(p.raised, 12, 10)
        textHAlignment = HAlignment.Left
    }

    // Shows an icon instead of a text
    selector("icon.button", p.style) {
        background = panel(p.raised, 6, 4)
    }

    selector("checkbox", p.style) {
        background = null
        insets = new Insets3f(2, 2, 2, 2)
        color = p.normalText
        highlightColor = p.activeText
        focusColor = p.activeText
        shadowColor = null
        onView = light("blue/bar_square_small_square.png", ColorRGBA.White.clone())
        offView = light("grey/bar_square_small_square.png", p.inset)
        buttonCommands = usualCommands
    }

    // Sliders, also used as scroll bars

    selector("slider", p.style) {
        insets = new Insets3f(2, 2, 2, 2)
    }

    selector("slider.range", p.style) {
        background = panel(p.inset, 0, 0)
    }

    selector("slider", "button", p.style) {
        background = panel(p.raised, 7, 1)
        insets = new Insets3f(0, 0, 0, 0)
    }

    selector("slider.thumb.button", p.style) {
        text = ""
        background = panel(p.accent, 0, 0)
        preferredSize = vec3(16, 16, 1)
    }

    ["left", "right", "up", "down"].each { side ->
        selector("slider.${side}.button".toString(), p.style) {
            buttonCommands = repeatCommands
        }
    }

    // Progress bars: blue, or for example new ElementId("red.progress")

    selector("progress.container", p.style) {
        background = panel(p.inset, 3, 3)
        insets = new Insets3f(2, 2, 2, 2)
    }

    selector("progress.value", p.style) {
        background = bar("blue")
    }

    ["green", "red", "yellow"].each { colour ->
        selector("${colour}.progress.value".toString(), p.style) {
            background = bar(colour)
        }
    }

    selector("progress.label", p.style) {
        insets = new Insets3f(0, 0, 0, 0)
        textHAlignment = HAlignment.Center
    }

    // Tabs and roll-up panels

    selector("tabbedPanel", p.style) {
        activationColor = p.activeText
    }

    selector("tabbedPanel.container", p.style) {
        background = panel(p.inset, 10, 8)
    }

    // The light shows which tab is selected
    selector("tab.button", p.style) {
        insets = new Insets3f(2, 0, 0, 2)
        color = p.normalText
        onView = light("blue/bar_square_small_square.png", ColorRGBA.White.clone())
        offView = light("grey/bar_square_small_square.png", p.inset)
    }

    // Its id ends in "title", but it is a button and not a window title
    selector("rollup.title", p.style) {
        fontSize = 16
    }

    selector("rollup", p.style) {
        background = panel(p.inset, 4, 4)
        insets = new Insets3f(2, 2, 2, 2)
    }

    // Lists

    // A line with several columns. Like that of a list item, its background can't be seen, but reacts to the mouse.
    selector("list.row", p.style) {
        insets = new Insets3f(1, 4, 1, 4)
        background = new QuadBackgroundComponent(color(0, 0, 0, 0))
    }

    // As far from the edge as the lines below, which are inside a list
    selector("list.titles", p.style) {
        insets = new Insets3f(0, 12, 0, 12)
        background = null
    }

    ["list.cell", "list.title.cell"].each { id ->
        selector(id, p.style) {
            color = p.normalText
            textVAlignment = VAlignment.Center
        }
    }

    selector("list.title.cell", p.style) {
        color = p.dimText
    }

    selector("list.container", p.style) {
        background = panel(p.inset, 6, 6)
        insets = new Insets3f(2, 2, 2, 2)
    }

    ["list.item", "selector.item"].each { id ->
        selector(id, p.style) {
            insets = new Insets3f(1, 4, 1, 4)
            color = p.normalText
            highlightColor = p.activeText
            // the selector shows which one was clicked
            focusColor = p.normalText
            shadowColor = null
            // can't be seen, but without it only the letters would react to the mouse
            background = new QuadBackgroundComponent(color(0, 0, 0, 0))
            textVAlignment = VAlignment.Center
        }
    }

    // Drawn over the selected item: blended so that its text stays readable
    selector("list.selector", p.style) {
        background = new QuadBackgroundComponent(p.selection)
        background.material.material.additionalRenderState.blendMode = p.blend
    }

    // Drop-downs and spinners

    selector("selector.container", p.style) {
        background = panel(p.inset, 4, 3)
        insets = new Insets3f(2, 2, 2, 2)
    }

    selector("selector.popup", p.style) {
        background = panel(p.window, 4, 4)
    }

    selector("selector.down.button", p.style) {
        background = panel(p.raised, 7, 1)
        insets = new Insets3f(0, 0, 0, 0)
    }

    selector("spinner", p.style) {
        background = panel(p.inset, 4, 3)
        insets = new Insets3f(2, 2, 2, 2)
    }

    selector("spinner.value", p.style) {
        insets = new Insets3f(1, 4, 1, 4)
        color = p.normalText
        textVAlignment = VAlignment.Center
    }

    selector("spinner", "button", p.style) {
        background = panel(p.raised, 7, 0)
        insets = new Insets3f(0, 0, 0, 0)
        buttonCommands = repeatCommands
    }

    // Message boxes

    selector("optionPanel", p.style) {
        background = windowPanel(p.window)
    }

    selector("optionPanel.message.label", p.style) {
        insets = new Insets3f(6, 6, 12, 6)
    }
}
