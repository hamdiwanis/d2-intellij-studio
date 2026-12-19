# Marketplace listing: D2 Studio

Uploaded on 8 December 2026: https://plugins.jetbrains.com/plugin/37165-d2-studio (in JetBrains moderation, about two
working days). The nine images below are on the page.

What goes into the upload form at https://plugins.jetbrains.com/plugin/add and the plugin page after it.

| Field | Value |
| --- | --- |
| File | `build/distributions/d2-0.1.0.zip` |
| Name | D2 Studio (read from the zip) |
| Plugin ID | `com.hamdiwanis.d2` (read from the zip) |
| Version | 0.1.0 |
| Compatible with | 2026.2 (build 262) and later; only 2026.3 is tested |
| License | Apache-2.0: https://github.com/hamdiwanis/d2-intellij-studio/blob/master/LICENSE |
| Source code | https://github.com/hamdiwanis/d2-intellij-studio |
| Issue tracker | https://github.com/hamdiwanis/d2-intellij-studio/issues |
| Tags | Modeling and CASE tools (the form offers a fixed list) |
| Price | Free |
| Channel | Stable |

The description and change notes are taken from `plugin.xml` inside the zip.

## Images

Illustrations, not captures of the IDE: the diagrams are real d2 renders and the code is coloured the way the
plugin colours it, but the windows and popups are drawn. 2560 x 1600 PNG each. Rebuild with
`python3 store/src/build.py`.

| File | Shows |
| --- | --- |
| `00-overview.png` | All features at a glance: nine cards, each with a small illustration (first image) |
| `01-live-preview.png` | Live preview beside the code |
| `02-click-to-source.png` | Click a shape to jump to its text, caret frame, board switcher |
| `03-errors-and-fixes.png` | Compiler errors, inspections and quick fixes |
| `04-completion.png` | Completion and Quick Documentation |
| `05-navigate-and-rename.png` | Go to declaration, find usages and rename across imports |
| `06-intentions.png` | Alt-Enter intentions |
| `07-colours.png` | Colour by type, and a colour per name |
| `08-blocks-hints-templates.png` | Markdown in block strings, hints, gutter icons, templates |

## Before the first upload

- Sign in to the Marketplace and accept the JetBrains Marketplace Developer Agreement (yours to read and accept).
- The first upload is reviewed by JetBrains before the plugin becomes public, usually within a few working days.
- The plugin icon is the D2 logo, which belongs to Terrastruct. The description says the plugin is not affiliated
  with them; JetBrains or Terrastruct may still ask for a different icon.
