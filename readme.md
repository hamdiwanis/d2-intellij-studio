# D2 Studio: D2 for JetBrains IDEs

Support for the [D2](https://d2lang.com) diagram language in IntelliJ-based IDEs (2026.2 and later).

## Features

- **Live preview** beside the editor: renders unsaved text in the background, with zoom, pan, fit and export to SVG, PNG or PDF. Two fingers on the trackpad pan (by exactly what was scrolled), a pinch zooms around the pointer (macOS), and so does the wheel with Cmd/Ctrl; double-click fits. A diagram that does not compile is skipped and the last valid render stays on screen. Icons are loaded by the preview itself, so one that cannot be downloaded leaves a gap instead of failing the diagram; a layout engine chosen in an imported file (`vars.d2-config.layout-engine`) is respected.
- **Preview and text together**: click a shape or connection in the preview to put the caret where it is written; the shape the caret is in is marked in the preview. A diagram with `layers`, `scenarios` or `steps` gets a board switcher in the preview toolbar, and the preview follows the caret into the board it is in.
- **Gutter icons**: an outline of the shape type beside `shape: cylinder`, and the picture beside `icon: https://...` (fetched once in the background) or a local image path.
- **New | D2 Diagram**: an empty file, or a flowchart, sequence diagram, tables (ERD), grid or layers to start from.
- **Syntax highlighting** with a colour settings page (Settings | Editor | Color Scheme | D2). Names are coloured by what they stand for: shapes, classes (where defined and after `class:`), and boards each have a colour. Optionally (Settings | Tools | D2, off by default) every shape, class and variable has a colour of its own, the same wherever it is written: a shape in a connection, a class after `class:`, a variable in `${...}`.
- **Errors and warnings from the d2 compiler** underlined in the editor. When your d2 has one (0.10.1 does), they come from d2's own language server (`d2 lsp`): one process that stays running, instead of one per check.
- **Inspections with quick fixes**: unknown shapes and other fixed values, undefined classes, style numbers out of range, hex colours without quotes, deprecated names, properties set twice, unused classes and variables, imports of files that do not exist (Settings | Editor | Inspections | D2).
- **Completion** for keywords, style properties, shape names, enum values, class names, variables inside `${}`, file paths after `@` and the shapes already on the same board.
- **Navigation**: go to declaration, find usages and rename for shapes, classes (`class: x`), variables (`${x.y}`) and boards (`link: layers.x`); Cmd/Ctrl-click an `@import` to open the file, a `near: a.b` to go to the shape, or the `[0]` of `(a -> b)[0]` to go to that connection.
- **Imports**: names follow `...@file`, `key: @file` and `@file.key`, so go to declaration, completion, find usages and rename work across files. Renaming or moving an imported file updates the imports of it; `@` completes file paths; Go to Symbol finds shapes, classes and variables in the whole project.
- **Boards**: every entry of `layers` has its own shapes; `scenarios` and `steps` also see the shapes of the board they build on, so renaming a shape follows it into them.
- **Quick Documentation** (F1 / Ctrl-Q, or hover): what a keyword or style property does, the values it takes and a link to the D2 docs; for a shape its label, shape type, class and where it is declared; for a variable its value; for a class what it sets. Also shown for keywords in the completion list.
- **Inlay hints**: the value of a variable after `${name}` (not for URLs); optionally the allowed range after a numeric style value (Settings | Editor | Inlay Hints | Values | D2, off by default).
- **Typing**: Enter indents inside `{ }` and `[ ]`, keeps the indent inside `|md` text blocks and closes a text block or `"""` comment when pressed after its opener; indentation is two spaces, like `d2 fmt`.
- **Live templates**: `shp`, `conn`, `sql`, `cls`, `seq`, `grid`, `var`, `md`, `layer` (Settings | Editor | Live Templates | D2).
- **Editing actions**: Surround With a container, Move Statement Up/Down (a shape moves with its whole map), Join Lines (`a; b`), Extend Selection through map contents and quoted text, breadcrumbs showing the containers around the caret.
- **Intentions** (Alt-Enter): convert `a.b: x` to a nested map and back; merge a later declaration of a shape into the first; flip an arrow; split a chain `a -> b -> c` into separate connections; extract a value to `vars` and inline a variable; extract a shape's `style` to a class and inline a class; delete a shape with everything that mentions it (Settings | Editor | Intentions | D2).
- **Languages inside block strings**: the text of `|md ... |`, `|latex ... |`, `|go ... |`, `|sql ... |` and so on is highlighted, completed and checked as that language, when the IDE has support for it (Markdown is bundled; LaTeX needs a plugin such as TeXiFy). A block without a tag is Markdown, as in D2. `${variables}` inside stay D2, so navigation and rename still work on them.
- **Structure view**, code folding, brace and quote matching, line and block comments, colour swatches for `fill`, `stroke` and `font-color`.
- **Reformat Code** through `d2 fmt` (also works with the IDE's "Reformat code" action on save).

The preview, error checking and formatting need the [d2 command line tool](https://d2lang.com/tour/install). The plugin looks on `PATH` and in the usual install locations; set a path explicitly under **Settings | Tools | D2**.

## Settings (Settings | Tools | D2)

| Setting | Default | Meaning |
| --- | --- | --- |
| d2 executable | detect | Path to `d2` |
| Layout engine | `tala` | `tala`, `elk`, `dagre` or d2's default. A diagram that sets `layout-engine` in `vars.d2-config` keeps its own; an engine this d2 does not have falls back to d2's default |
| Theme / Dark theme | 0 / 200 | The dark theme is used while the IDE is dark |
| Sketch mode | off | Hand-drawn look |
| Update the preview while typing | on | Off = update on save only |
| Check for errors with d2's language server | on | Off, or with a d2 that has none: `d2 validate` runs for each check |
| Give every shape, class and variable its own colour | off | Off = one colour per kind, from the colour scheme. On = a colour per name, picked from the name out of twelve |
| Write `<name>.svg` next to the `.d2` file on save | on | Overwrites an existing file of that name; always rendered with the light theme, with the icons inside the file (linked instead when one cannot be downloaded) |

## Building

```bash
./gradlew buildPlugin
```

```bash
./gradlew test
```

```bash
./gradlew runIde
```

The build downloads the IDE named by `platformVersion` in `gradle.properties`; `./gradlew verifyPlugin` checks compatibility against that same IDE, so nothing else is downloaded. To build against an installed IDE without downloading, add `-PlocalIdePath="/Applications/IntelliJ IDEA.app"`.

The lexer (`src/main/grammars/D2.flex`) and grammar (`src/main/grammars/D2.bnf`) are generated into `src/main/gen` on every build; that folder is not checked in.

## Layout

| Package | Contents |
| --- | --- |
| `lexer`, `parser`, `psi`, `D2ParserDefinition` | Lexer adapter, PSI helpers, name resolution (`D2Resolve`), imports (`D2Imports`) |
| `highlight` | Highlighter, colour page, annotators, colour swatches |
| `editing` | Commenter, brace matcher, quote handler, folding, Enter handling, live template context, Surround With, Move Statement, Join Lines, selection, breadcrumbs |
| `inspection` | Inspections and their quick fixes |
| `intention` | Alt-Enter intentions; text edits shared in `D2Edit` |
| `completion`, `reference`, `structure` | Completion, references/rename/find usages, Go to Symbol, structure view |
| `index` | File indexes: who imports a file, which names a file contains |
| `exec` | Finding and running `d2`, parsing its errors, the `d2 lsp` client, results shared between check and preview |
| `editor` | Split editor, preview, link between text and diagram (`D2PreviewLink`), missing-d2 banner |
| `injection` | The language of a block string's tag, injected into its text |
| `gutter`, `actions` | Gutter icons (shape outlines, icon pictures), New D2 Diagram and its templates in `resources/fileTemplates` |
| `documentation`, `hints` | Quick Documentation (texts in `D2Docs`), inlay hints |
| `format`, `settings` | `d2 fmt` formatter, the indent model used while typing, settings page |

## Roadmap: a smarter editor

Ordered by value for the effort. Each step builds on the PSI and name resolution that are already in place.

1. **Inspections with quick fixes**: done. Left out on purpose: "connection to a shape mentioned only once", because one mention is normal in D2 and it would flag most diagrams.
2. **Resolve everything that has a name**: done, within one file. Not done: completion of board paths after `link:` and of shape paths after `near:`; a warning for a `link` to a board that does not exist.
3. **Cross-file support**: done. Not done: a file sees the names of the files it imports, but not those of the files that import it (D2 allows both); moving the importing file itself does not rewrite its own relative imports; the keys after the file in `@file.key` are not links.
4. **Documentation and hints**: done. Not done: documentation for single values (what `cylinder` or `cf-many` looks like), and theme names next to theme IDs.
5. **Typing and editing**: done. Not done: closing `|` or `"""` as you type them (they are closed when you press Enter after the opener); a backspace handler of the plugin's own (the IDE's smart backspace now works from the indent model).
6. **Intentions and refactorings**: done, as Alt-Enter intentions. Not done: "Move shape into a container" (needs a chooser for the target); a Safe Delete refactoring with a usages dialog (the delete intention removes the shape and its connections at once, in the current file only); inlining a variable or class that other files import.
7. **Language injection**: done. Not done: Enter inside a block keeps the block's indent but does not use the inner language's own Enter behaviour (such as continuing a Markdown list); a language cannot be chosen for a tag the IDE does not know.
8. **Preview and editor working together**: done. Not done: Export and the `.svg` written on save still take the root board only (d2 writes a folder of files for several boards); the caret on a connection does not mark that connection; shapes that come from an imported file are marked but a click on them does not open the other file.
9. **Performance and reliability**: done.
   - The error check and the preview share what d2 said about a text for a few seconds: a text that does not compile is not rendered, and a text that has just rendered is not checked again.
   - Every `{ }` map is parsed only when something looks inside it, and parsed again on its own when it is edited, as long as its braces match (`D2BlockElementType`).
   - Errors come from `d2 lsp` (`D2LanguageServer`). Only its diagnostics are used; completion, navigation and rename stay the plugin's own, which know about boards, imports and classes. The preview still starts one d2 process per render: the language server does not render.
