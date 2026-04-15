# CC: Terminals

GUI-based terminal peripheral blocks for CC:Tweaked.

**Minecraft 1.21.1** | **CC:Tweaked 1.117.0+** | **Fabric & NeoForge**

## Content

- Terminal and Advanced Terminal blocks
- Full `term` API exposed as a peripheral (type `"terminal"`)
- GUI opens on right-click
- Keyboard events forwarded to attached computers on both variants
- Mouse events forwarded on Advanced Terminal only
- `computercraft:terminal_size` data component support
- Cursor blink state reflected on the block model
- Bundled `terminal` program with shell autocompletion
- Compatible with CC: Graphics (0.1.4+)

## Blocks

- **Terminal** - grayscale display, keyboard input
- **Advanced Terminal** - color display, keyboard and mouse input

## Events

Events fired on attached computers when a player interacts with the terminal GUI:

| Event | Arguments | Terminal | Advanced |
|---|---|---|---|
| `terminal_key` | `side, key, isRepeat` | yes | yes |
| `terminal_key_up` | `side, key` | yes | yes |
| `terminal_char` | `side, character` | yes | yes |
| `terminal_paste` | `side, text` | yes | yes |
| `terminal_mouse_click` | `side, button, x, y` | - | yes |
| `terminal_mouse_up` | `side, button, x, y` | - | yes |
| `terminal_mouse_drag` | `side, button, x, y` | - | yes |
| `terminal_mouse_scroll` | `side, direction, x, y` | - | yes |

## Programs

```
terminal <side> <program> [arguments]
```

Redirects output to the terminal peripheral and translates `terminal_*` events into standard events (`key`, `char`, `mouse_click`, etc.) so any program runs unmodified.

## License

MIT
