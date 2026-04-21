# Pixel Checkers

Modular JavaFX checkers game with:

* Local login and account creation using file storage
* Home screen with solo, local, and online play modes
* Easy, medium, and hard AI opponents
* Full checkers rules including forced captures, multi-jumps, king promotion, and win detection
* Theme system that loads your own pixel-art PNG files per theme

## Project Structure

```text
src/main/java/checkers
  auth/
  menu/
  game/
  ai/
  network/
  theme/
  ui/
  model/
```

## Run In IntelliJ

1. Open the project folder as a Maven project.
2. Let IntelliJ import dependencies from `pom.xml`.
3. Run `checkers.Main`.

## Run With Maven

```bash
mvn javafx:run
```

## Notes

* Account data is stored locally in `~/.pixel-checkers/accounts.txt`.
* Online mode uses TCP sockets on port `55555`.

## Add Your Own Pixel Art

Drop your PNGs into the matching theme folder under `src/main/resources/themes/`:

```text
src/main/resources/themes/default/
  login-background.png
  menu-background.png
  tutorial-background.png
  game-background.png
  board.png
  light-tile.png
  dark-tile.png
  p1.png
  p2.png
  p1-king.png
  p2-king.png
```

Repeat the same file names for the other built-in themes:

* `src/main/resources/themes/wood/`
* `src/main/resources/themes/garden/`
* `src/main/resources/themes/pastel/`

Notes:

* `login-background.png`, `menu-background.png`, `tutorial-background.png`, and `game-background.png` are optional full-screen background art slots for your own designs.
* `board.png` is optional and should be a full 8x8 board image.
* `p1` is the Player 1 piece art.
* `p2` is the Player 2 piece art.
* `p1-king` and `p2-king` are the promoted king versions.
* If `board.png` is present, the game uses that full board image instead of per-tile images.
* If a file is missing, the app falls back to placeholder artwork so the game still runs.

