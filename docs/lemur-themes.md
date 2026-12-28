# Lemur themes

Findings about [Lemur](https://github.com/jMonkeyEngine-Contributions/Lemur), the UI library for jMonkeyEngine, and how to make a theme for it. Our own two themes are described [at the end](#our-themes).

What was examined, all next to this repository:

| Folder | What it is |
|---|---|
| `../Lemur` | Lemur source, version 1.17.0-SNAPSHOT, with demos |
| `../MedievalTheme` | A finished third-party theme: one Groovy file and PNGs |
| `../kenney_ui-pack-space-expansion` | Kenney's "UI Pack: Sci-fi (2.0)", CC0: the images for our theme |

Items marked **(checked)** were tested by running the game's own library versions without a window. The rest comes from reading the source.

## Summary

- A theme is one Groovy file plus images. No Java is needed, apart from loading it.
- **The game uses Lemur 1.16.0 and lemur-proto 1.13.0, but `../Lemur` is 1.17.0-SNAPSHOT.** They differ in ways that matter, see [Version differences](#version-differences).
- MedievalTheme is a good template for the structure, but it leaves out several elements and has flaws not to copy.
- Our themes are a separate pair of styles, dark and light, not an extension of `glass`. See [Our themes](#our-themes).

## How Lemur styling works

### Loading a theme

```java
GuiGlobals.initialize(app);
BaseStyles.loadStyleResources("themes/medieval/medieval.groovy");
GuiGlobals.getInstance().getStyles().setDefaultStyle("medieval");
```

- The path is a classpath resource. Every resource with that same path is loaded, which is how lemur-proto adds its own part to `glass`.
- For our own path, only our file is loaded. **The styles that lemur-proto has for lists, spinners and so on belong to `glass`, so our theme must define them itself.**
- Styles are applied when an element is constructed. Load the theme before creating any UI; existing elements don't change afterwards.
- Groovy must be on the classpath. `jme-shared` already has it.

### Element ids and selectors

Each element has an id, made of parts separated by dots, and a style name. A slider's thumb is `slider.thumb.button`. A selector sets attributes for matching ids:

```groovy
selector("medieval") { ... }                    // everything in the style
selector("button", "medieval") { ... }          // ids that end in "button"
selector("slider.up.button", "medieval") { ... } // ids that end in "slider.up.button"
selector("slider", "button", "medieval") { ... } // "button" anywhere inside "slider"
```

For the id `A.B.C`, the first selector that sets an attribute wins, in this order:

1. `A.B.C`, then `B.C`
2. `B` contains `C`, then `A` contains `C`
3. `C`
4. the style's own defaults
5. Lemur's built-in defaults, the "root" style

Matching runs from the **end** of the id. So `title.label` inherits everything from `label`, but `titleLabel` inherits nothing. **Name variants with a dot**: `dark.container`, not `darkContainer`.

Setting an attribute to `null` means "none" and stops the search. MedievalTheme does this with `buttonCommands = null` for the slider thumb.

### Helpers in the Groovy file

| Helper | Notes |
|---|---|
| `color(r, g, b, a)` | Converted for gamma correction when that is on. Use it instead of `new ColorRGBA(...)` |
| `texture(name: "...", generateMips: false)` | Turn mipmaps off for UI images, or they get blurry |
| `font("....fnt")` | Loads a bitmap font |
| `vec3(x, y, z)`, `vec2(x, y)` | |

Values such as backgrounds are cloned for each element. Inside the file, still call `.clone()` when two selectors use the same background and one of them changes it, for example with `setMargin`.

### Attributes

| Element | Attributes |
|---|---|
| Panel (every element) | `background`, `border`, `insets`, `insetsComponent`, `preferredSize`, `alpha`, `effects` |
| Container | also `layout` |
| Label | also `text`, `color`, `font`, `fontSize`, `textHAlignment`, `textVAlignment`, `maxWidth`, `shadowColor`, `shadowOffset`, `icon` |
| Button | also `highlightColor`, `highlightShadowColor`, `focusColor`, `focusShadowColor`, `buttonCommands` |
| Checkbox | also `onView`, `offView` |
| TextField | Panel attributes, `text`, `color`, `font`, `fontSize`, alignments, `singleLine`, `preferredWidth`, `preferredLineCount`, `preferredCursorWidth` |
| TabbedPanel | also `activationColor` (text colour of the selected tab) |
| ListBox | also `visibleItems`, `cellRenderer`, `scrollOnHover`, `listCommands` |

Two kinds of spacing:

- `insets`: space **outside** the background.
- the background's margin (`background.setMargin(x, y)`): space **between** the background's edge and the content.

### Backgrounds

- `QuadBackgroundComponent`: one colour, or a texture stretched as a whole.
- `TbtQuadBackgroundComponent`: a 3×3 image (nine-patch). The corners keep their size and the middle stretches. This is the one to use for panels and buttons.
- `IconComponent`: an image that isn't stretched, for icons and checkboxes.

```groovy
TbtQuadBackgroundComponent.create(
        texture(name: "panel.png", generateMips: false),
        1,              // image scale
        6, 6, 58, 58,   // x1, y1, x2, y2: where the image is cut
        1f, false)      // z offset, lit
```

- The cuts are measured in pixels from the **lower left** corner, while image editors count from the top.
- The margin starts as `x1, y1`, so big corners also mean a lot of padding. Set the margin explicitly.
- The margin is the same at the top and bottom, and at the left and right.
- An element narrower than its two corners together is drawn wrongly, because the cuts cross.
- Cut slightly inside the plain area, or the border colour bleeds into the stretched part.
- Place windows on whole pixels, or images look blurry.
- `setColor` tints the image. With light grey images, one PNG can serve several colours, and an alpha below 1 makes it see-through.

### Button behaviour

`buttonCommands` maps actions (`Down`, `Up`, `Click`, `HighlightOn`, `HighlightOff`, `FocusGained`, `FocusLost`, `Hover`, `Enabled`, `Disabled`) to commands. By default only the text colour changes on hover and focus. Changing the image on hover, press or disable takes commands like these.

## Elements a theme should cover

| Element | Ids |
|---|---|
| Container, Label, Button | `container`, `label`, `button` |
| Checkbox | `checkbox` |
| TextField, PasswordField | `textField`, `password.textField` |
| Slider | `slider`, `slider.range`, `slider.thumb.button`, `slider.left.button`, `slider.right.button`, `slider.up.button`, `slider.down.button` |
| ProgressBar | `progress.container`, `progress.value`, `progress.label` |
| TabbedPanel | `tabbedPanel`, `tabbedPanel.tabButtons`, `tabbedPanel.container`, `tabbedPanel.tab.button` |
| RollupPanel | `rollup`, `rollup.titlebar`, `rollup.title` |
| ListBox (proto) | `list.container`, `list.items`, `list.item`, `list.selector`, `list.slider...` |
| Selector, a drop-down (proto) | `selector.container`, `selector.item`, `selector.popup`, `selector.down.button`, `selector.list...` |
| Spinner (proto) | `spinner`, `spinner.value`, `spinner.buttons.container`, `spinner.up.button`, `spinner.down.button` |
| OptionPanel, a message box (proto) | `optionPanel`, `optionPanel.container`, `optionPanel.title.label`, `optionPanel.message.label`, `optionPanel.buttons`, `optionPanel.button` |
| ColorChooser (proto), PropertyPanel (props) | `colorChooser...`, `properties...`; only if we use them |
| Not Lemur's own, but common | `title` in our old UI, `window.title.label` in the demos |

Watch out for:

- **A tab is a Checkbox with a `button` id.** It takes the look of `button`, not `checkbox`. Only its text colour shows which tab is selected, unless `onView` and `offView` icons are set or Java code changes the background.
- **`rollup.title` is a Button, but its id doesn't end in `button`**, so it needs its own selector.
- **The scroll bar of a list is a Slider**, `list.slider`. `slider` rules apply to it.
- **The default list selection inverts colours.** Always set `list.selector`.
- **`new DefaultCellRenderer(style)` gives list items the id `button`.** Pass `new ElementId("list.item")` as well.

## What the demos show

The demos are in `../Lemur/examples/demos/src/main/java/demo`. `DemoLauncher` starts them, and `MainMenuState` lists them all.

| Demo | Shows |
|---|---|
| `DemoLauncher` | Setting up Lemur and loading `glass` |
| `MainMenuState` | A menu window; opening and closing screens as app states |
| `PopupPanelDemoState`, `OptionPanelDemoState` | Popups, modal popups with a dimmed background, message boxes |
| `ListBoxDemoState` | A list with adding, inserting and removing |
| `TabbedPanelDemoState` | Tabs, and following the selected one |
| `CheckboxAndRollupDemoState` | Checkbox icon positions, radio-button groups (1.17 only), roll-up panels |
| `IconDemoState`, `TextAlignmentDemoState` | Icon sizes, and text and icon alignment in buttons |
| `TextEntryDemoState`, `FormattedTextEntryDemoState` | Text fields, input filters, passwords |
| `TextStyleDemoState` | Setting styles from Java; fonts per element id (`fontName` is 1.17 only) |
| `WordWrapDemoState`, `DynamicInsetsState`, `PanelAlphaDemoState` | Word wrap, centring, fading a whole window |
| `DragDemoState` | Dragging a window by its title bar |
| `DragAndDropDemoState`, `ViewPortDemoState` | Drag and drop in 3D, a UI in its own viewport |

Also `BasicDemo` in Lemur itself (styles set from Java), `ProtoDemo` in lemur-proto (list, message box, colour chooser), and `examples/LemurGems` (camera control and picking, not styling).

Useful habits from them:

- Add `ConsumingMouseListener.INSTANCE` to a window so clicks don't go through to the map.
- Read values with `model.createReference()` and check `update()` each frame.
- To find an element's id, add `StyleDebugMouseListener`: a middle click prints it.

## The `glass` theme

It is `../Lemur/src/main/resources/com/simsilica/lemur/style/base/glass-styles.groovy`, and 1.16.0 has the same file. It needs very few images: a few small grey gradients and borders, tinted with `setColor`. A pressed button moves by one pixel. `slider...button` commands repeat the click while the mouse button is held.

lemur-proto adds list, selector, spinner, message box and colour chooser styles, in `../Lemur/extensions/LemurProto/src/main/resources/`, same path. Copy from both files as a checklist.

## MedievalTheme

One file, `medieval.groovy`, and Kenney's RPG images. Its structure is worth copying:

1. Backgrounds and icons as variables at the top
2. Text colours as variables
3. Button commands
4. One selector per element, with extra ids for variants

It covers Container, Label, Button, Slider, ProgressBar, ListBox and Checkbox.

**Missing (checked):**

- Text fields are plain black boxes.
- Tabs look like buttons, with no sign of the selected one except Lemur's default cyan text.
- Roll-up panels, spinners and message boxes have no background of their own, and neither has a slider's track.
- A progress bar without a variant id gets the brown window panel as its background.

**Don't copy:**

- **Variant names without a dot.** `new Container(new ElementId("darkContainer"))` followed by `addChild` crashes in Lemur 1.16 with a `NullPointerException`, because the id doesn't inherit a layout from `container`. `dark.container` works **(checked)**.
- **The pressed command overwrites the background with the standard grey one.** Any button with another background loses it after the first click **(checked)**.
- **A pressed button gets 8 pixels lower in height**, from 41 to 33 **(checked)**, so the elements around it can move. The code tries to correct it with `getPreferredSize().y -= 4`, but that changes a copy and does nothing.
- **Focus isn't visible**, because `focusColor` equals the normal colour. Keyboard users can't see where they are.
- **Checkbox icons are 100×100 images scaled to 0.3.** Use images of the right size.

Its images are CC0 but don't suit a space game. The theme's code is BSD 3-Clause, so credit it in `NOTICE.md` if we copy parts of it.

## Version differences

| | 1.16.0 (the game) | 1.17.0-SNAPSHOT (`../Lemur`) |
|---|---|---|
| Font of a Label or Button in a style | `font` only; `fontName` is ignored **(checked)** | `fontName`, with `font` still working |
| Font of a TextField in a style | `font` | `font` |
| Container whose id doesn't end in `container` | no layout, crashes on `addChild` **(checked)** | gets a layout |
| `CheckboxModelGroup` (radio buttons) | missing | present |
| `new IconComponent(path, scale)` | missing | present |

So **use `font = font("...")`**, which works for all elements in both versions, and read the 1.16.0 source when in doubt.

## Earlier UI work in the game

- The only UI code is in `stash/v01`. It uses labels and buttons most, and `title` and `container.table` as its own ids. `Window` in `galaxy-app` is a window with a title and a close button.

## The Kenney pack

- `PNG/Extra`: light grey panels and buttons, dark insets, dark bar backgrounds, cursors, crosshairs.
- `PNG/Blue`, `Green`, `Grey`, `Red`, `Yellow`: bars, buttons with a coloured header, crosshairs.
- `Default` is normal size, `Double` is twice that, for high-resolution screens. `Vector` has the sources.
- `Font`: Kenney Future and Kenney Future Narrow, as TTF. jMonkeyEngine needs bitmap fonts (`.fnt` and a PNG), so they must be converted first, for example with Hiero or BMFont. Check that they have every character we need.
- There are **no checkbox images**. Use small square bars, such as `bar_square_small_square.png` (16×16), on a dark outline.
- `panel_glass*` images are opaque in the middle. The glass look comes from `setColor` with a lower alpha.
- `panel_rectangle` and `panel_square` are darker grey, meant as insets.

### Cuts for the `Default` images

Measured from the PNGs, as `x1, y1, x2, y2`, ready for `create`. Double them for `Double`.

| Image | Size | Cuts |
|---|---|---|
| `panel_glass` | 64×64 | 6, 6, 58, 58 |
| `panel_glass_screws` | 64×64 | 12, 12, 52, 52 |
| `panel_glass_notches` | 64×64 | 17, 17, 47, 47 |
| `panel_glass_notches_top` | 64×64 | 17, 6, 47, 47 |
| `panel_square` / `panel_rectangle` | 64×64 / 192×64 | 6, 6, 58, 58 / 6, 6, 186, 58 |
| `button_square` / `button_rectangle` | 64×64 / 192×64 | 12, 12, 52, 52 / 12, 12, 180, 52 |
| `button_square_depth` / `button_rectangle_depth` | 64×64 / 192×64 | 12, 16, 52, 52 / 12, 16, 180, 52 |
| `bar_square_small` / `bar_square_large` | 96×16 / 96×24 | 4, 4, 92, 12 / 4, 4, 92, 20 |
| `bar_round_small` / `bar_round_large` | 96×16 / 96×24 | 8, 7, 88, 9 / 12, 11, 84, 13 |
| `button_square_header_large_rectangle` | 192×64 | 12, 12, 180, 30 |
| `button_square_header_small_rectangle` | 192×64 | 12, 12, 180, 46 |
| `button_square_header_blade_rectangle` | 192×64 | 110, 12, 180, 30 |
| `button_square_header_notch_rectangle` | 192×64 | 96, 12, 180, 30 |

- **Bars:** a small square bar can be as narrow as 8 pixels, but a large round one needs 24. A progress bar near 0% is narrower than that and will be drawn wrongly, so square bars are safer.
- **Headers:** with these cuts the header keeps its size, and so does the coloured part of a blade or notch header, so a long title won't fit. The equal top and bottom margin also wastes space. **A plain panel with a separate, tinted title label is simpler.**

## Our themes

![Both themes](galaxy-themes.png)

There are two styles, `galaxy-dark` and `galaxy-light`. Both come from one file, `jme-shared/src/main/resources/themes/galaxy/galaxy.groovy`: two sets of colours at the top, then rules that apply to both. To change a colour, edit the set; to change a shape or size, edit the rule once.

```java
new InitLemurState()                    // dark, the default
new InitLemurState(GalaxyTheme.LIGHT)
GalaxyTheme.LIGHT.use();                // later on; build the screen again afterwards
```

To see them, run `./gradlew :jme-shared:themeDemo`. It shows one of each element in both themes. When a theme covers a new element, add it to `ThemeSample`, which the demo and `GalaxyThemeTest` share.

Ids for variants:

| Id | Look |
|---|---|
| `window.container` | A window |
| `bar.container` | A bar along an edge of the program's window |
| `icon.button` | A button with an icon instead of a text |
| `inset.container` | A sunken area inside a window |
| `title.label`, or `title` | The title bar of a window |
| `dim.label` | Less important text |
| `green.progress`, `red.progress`, `yellow.progress` | Coloured progress bars; blue without an id |

- **A plain `Container` is invisible**, so it can be used for layout without drawing frames inside frames. A window needs `new ElementId("window.container")`.
- **Buttons change their tint** when hovered or pressed, so a button with its own background keeps it and its size.
- **Elements that already exist don't change theme.** If both themes are on screen at once, pass the style to every element: lists create their items later, with the default style of that moment.
- ColorChooser and PropertyPanel have no rules of their own.
- The font is still jMonkeyEngine's default.
