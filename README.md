# Bacillus: BaciGlyph (v0.1.0)

Minecraft Client-side Font Manager mod (with standalone Vanilla Resource Pack fallback) that lets players switch between built-in, local `.ttf`/`.otf`, and Google Fonts directly in-game without using Force Unicode.

## Project Structure

- `core/` — Pure Java 8 shared library (config, local font scanner, `.ttf`/`.otf` validator, Google Fonts URL parser & async importer, dynamic font JSON generator).
- `forge-1.16.5/` — Minecraft 1.16.5 Forge adapter (Forge 36.2.42, Java 8, Official Mojmap).
- `forge-1.20.1/` — Minecraft 1.20.1 Forge adapter (Forge 47.3.0, Java 17, Official Mojmap).
- `shared-assets/` — Built-in Thai fonts (`thai_pixel.ttf`, `thai_smooth.ttf`) bundled into all mod builds.
- `resourcepack/` — Standalone Vanilla Resource Pack fallback.

## Features (v0.1)

- **In-Game Font Settings Screen**: Open via `Mods -> Bacillus: BaciGlyph -> Config` or press `F9` (rebindable in Controls).
- **No Force Unicode Required**: Injects a hidden dynamic resource pack into `minecraft:default` directly.
- **Drag & Drop / Local Folder**: Drop `.ttf` or `.otf` files directly onto the settings window or put them in `.minecraft/config/baciglyph/fonts/local/`.
- **Google Fonts Import**: Paste a Google Fonts link (e.g. `https://fonts.google.com/specimen/Prompt`, `https://fonts.googleapis.com/css2?family=Kanit`) or simply type a family name (e.g. `Sarabun`) to download and cache `.ttf` files asynchronously into `.minecraft/config/baciglyph/fonts/google/`.
- **Live Typography Controls**: Adjust `Size`, `Shift Y`, `Oversample`, and `Keep Vanilla English` (`skipAscii`) with Thai preview.

## Build Commands

```powershell
# Run core unit tests
.\gradlew.bat :core:test

# Build Forge 1.20.1 mod jar
.\gradlew.bat :forge-1.20.1:build

# Build Forge 1.16.5 mod jar
.\gradlew.bat :forge-1.16.5:build

# Launch dev client
.\gradlew.bat :forge-1.20.1:runClient
.\gradlew.bat :forge-1.16.5:runClient
```
