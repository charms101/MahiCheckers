=== THEME SYSTEM (Item 10) ===

HOW TO ADD A NEW THEME
======================
1. Create a folder here:
     src/main/resources/themes/<YourThemeName>/
   (use lowercase for the folder name, e.g.  themes/ocean/ )

2. Add any of these image files inside the folder:
     login-background.png    — login screen background
     menu-background.png     — home page background
     tutorial-background.png — how-to-play background
     game-background.png     — game screen background
     board.png               — full board image (overrides tile images)
     light-tile.png          — light squares  (96×96 px recommended)
     dark-tile.png           — dark squares   (96×96 px recommended)
     p1.png                  — player 1 piece (96×96 px recommended)
     p2.png                  — player 2 piece (96×96 px recommended)
     p1-king.png             — player 1 king  (96×96 px recommended)
     p2-king.png             — player 2 king  (96×96 px recommended)

   Any file you omit falls back to the palette colour.

3. In ThemeManager.java, add a ThemePalette entry to the `palettes` map:
     "Ocean", new ThemePalette("#0a1a2e", "#102040", ...)

4. In HomePageUI.java inside buildThemeSection(), add "Ocean" to the themes list.

5. Rebuild — the new theme will appear on the home page.

EXISTING THEMES
===============
  Default  → themes/default/
  Wood     → themes/wood/
  Garden   → themes/garden/
  Pastel   → themes/pastel/
