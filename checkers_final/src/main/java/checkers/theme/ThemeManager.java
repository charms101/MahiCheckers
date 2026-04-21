package checkers.theme;

import checkers.game.PieceColor;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.image.Image;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

// =============================================================================
// ThemeManager.java
// WHAT:  Manages colour palettes and image assets for all themes.
//        Assets are loaded dynamically from resources/themes/<name>/ — no
//        hardcoded paths. Palettes provide fallback colours when images absent.
// ITEM 10: To add a new theme: (1) create folder in resources/themes/, (2) add
//          palette entry below, (3) add name to HomePageUI.buildThemeSection().
// =============================================================================

public class ThemeManager {
    private final ObjectProperty<String> currentTheme = new SimpleObjectProperty<>("Default");
    private final Map<String, ThemePalette> palettes = Map.of(
            "Default", new ThemePalette("#1F2937", "#253341", "#334155", "#4B5563", "#E5E7EB", "#9CA3AF", "#F9FAFB", "#EAB308", "#FB7185", "#F7F4EA", "#8B5A2B", "#D8C3A5", "#2B2B2B"),
            "Wood", new ThemePalette("#2B1D16", "#3C2A21", "#5D4037", "#8D6E63", "#F5E6D3", "#C7A58A", "#2C1810", "#C77937", "#EF4444", "#F2D7B6", "#6F4E37", "#D9B382", "#3A2418"),
            "Garden", new ThemePalette("#173B2D", "#244E3E", "#2E6B53", "#4B8B72", "#E6F4EA", "#B7D8C5", "#10271F", "#F59E0B", "#EC4899", "#D9F0C7", "#6A9F58", "#A5D296", "#245238"),
            "Pastel", new ThemePalette("#453850", "#6B5B95", "#A493C0", "#D6CDEA", "#FFF7FB", "#B8AACD", "#FAE5F0", "#F59EAA", "#7DD3FC", "#F9D7E8", "#C18BAA", "#F3B7D2", "#755E7A")
    );
    private final Map<String, ThemeAssets> cache = new HashMap<>();

    public ObjectProperty<String> currentThemeProperty() {
        return currentTheme;
    }

    public void setCurrentTheme(String themeName) {
        if (palettes.containsKey(themeName)) {
            currentTheme.set(themeName);
        }
    }

    public String getCurrentTheme() {
        return currentTheme.get();
    }

    public Set<String> getAvailableThemes() {
        return palettes.keySet();
    }

    public ThemePalette getPalette() {
        return palettes.get(getCurrentTheme());
    }

    public ThemeAssets getAssets() {
        return cache.computeIfAbsent(getCurrentTheme(), this::buildAssets);
    }

    /**
     * ITEM 10: Dynamic theme asset loader.
     * Loads image assets from:  src/main/resources/themes/<theme_name>/
     *
     * Each theme folder may contain these optional image files:
     *   login-background.png   — Login screen background
     *   menu-background.png    — Home page background
     *   tutorial-background.png — How to Play background
     *   game-background.png    — Game screen background
     *   board.png              — Full board image (overrides tile rendering)
     *   light-tile.png         — Light squares
     *   dark-tile.png          — Dark squares
     *   p1.png                 — Player 1 piece
     *   p2.png                 — Player 2 piece
     *   p1-king.png            — Player 1 king
     *   p2-king.png            — Player 2 king
     *
     * HOW TO ADD A NEW THEME (Developer):
     *   1. Create folder: src/main/resources/themes/<your_theme_name>/
     *   2. Add any of the above image files (missing files fall back to palette colours)
     *   3. Add an entry to the `palettes` map at the top of this class
     *   4. Add the theme name to the List<String> in HomePageUI.buildThemeSection()
     *   No other code changes needed.
     *
     * FUTURE: To load themes from external directories (user-added themes at runtime),
     * replace getResourceAsStream with a Files.newInputStream from a configurable path.
     */
    private ThemeAssets buildAssets(String themeName) {
        ThemePalette palette = palettes.get(themeName);
        String themeFolder = themeName.toLowerCase();
        return new ThemeAssets(
                loadOptionalImage(themeFolder, "login-background.png"),
                loadOptionalImage(themeFolder, "menu-background.png"),
                loadOptionalImage(themeFolder, "tutorial-background.png"),
                loadOptionalImage(themeFolder, "game-background.png"),
                loadOptionalImage(themeFolder, "board.png"),
                loadImageOrFallback(themeFolder, "light-tile.png", () -> createTileImage(palette.lightTile())),
                loadImageOrFallback(themeFolder, "dark-tile.png", () -> createTileImage(palette.darkTile())),
                loadImageOrFallback(themeFolder, "p1.png", () -> createPieceImage(palette.redPiece(), false)),
                loadImageOrFallback(themeFolder, "p2.png", () -> createPieceImage(palette.textPrimary(), false)),
                loadImageOrFallback(themeFolder, "p1-king.png", () -> createPieceImage(palette.redPiece(), true)),
                loadImageOrFallback(themeFolder, "p2-king.png", () -> createPieceImage(palette.textPrimary(), true))
        );
    }

    private Image loadImageOrFallback(String themeFolder, String fileName, ImageSupplier fallbackSupplier) {
        String resourcePath = "/themes/" + themeFolder + "/" + fileName;
        try (InputStream stream = ThemeManager.class.getResourceAsStream(resourcePath)) {
            if (stream != null) {
                return new Image(stream);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load theme asset: " + resourcePath, exception);
        }
        return fallbackSupplier.get();
    }

    private Image loadOptionalImage(String themeFolder, String fileName) {
        String resourcePath = "/themes/" + themeFolder + "/" + fileName;
        try (InputStream stream = ThemeManager.class.getResourceAsStream(resourcePath)) {
            if (stream != null) {
                return new Image(stream);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load theme asset: " + resourcePath, exception);
        }
        return null;
    }

    private Image createTileImage(String hex) {
        BufferedImage bufferedImage = new BufferedImage(96, 96, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = bufferedImage.createGraphics();
        Color base = Color.decode(hex);
        graphics.setColor(base);
        graphics.fillRect(0, 0, 96, 96);
        graphics.setColor(base.brighter());
        for (int y = 0; y < 96; y += 12) {
            for (int x = ((y / 12) % 2) * 6; x < 96; x += 12) {
                graphics.fillRect(x, y, 6, 6);
            }
        }
        graphics.dispose();
        return bufferedToFx(bufferedImage);
    }

    private Image createPieceImage(String baseHex, boolean king) {
        String[][] template = king ? KING_TEMPLATE : PIECE_TEMPLATE;
        BufferedImage bufferedImage = new BufferedImage(96, 96, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = bufferedImage.createGraphics();

        Map<String, Color> palette = Map.of(
                ".", new Color(0, 0, 0, 0),
                "A", Color.decode(baseHex).darker(),
                "B", Color.decode(baseHex),
                "C", Color.decode(baseHex).brighter(),
                "D", Color.WHITE
        );

        int pixelSize = 4;
        for (int row = 0; row < template.length; row++) {
            for (int col = 0; col < template[row].length; col++) {
                Color color = palette.get(template[row][col]);
                if (color != null && color.getAlpha() > 0) {
                    graphics.setColor(color);
                    graphics.fillRect(col * pixelSize, row * pixelSize, pixelSize, pixelSize);
                }
            }
        }
        graphics.dispose();
        return bufferedToFx(bufferedImage);
    }

    private Image bufferedToFx(BufferedImage bufferedImage) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ImageIO.write(bufferedImage, "png", outputStream);
            return new Image(new ByteArrayInputStream(outputStream.toByteArray()));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to build theme artwork.", exception);
        }
    }

    public Image getPieceImage(PieceColor color, boolean king) {
        ThemeAssets assets = getAssets();
        if (color == PieceColor.RED) {
            return king ? assets.redKing() : assets.redPiece();
        }
        return king ? assets.blackKing() : assets.blackPiece();
    }

    public record ThemePalette(
            String background,
            String panel,
            String inputBackground,
            String border,
            String textPrimary,
            String textMuted,
            String buttonText,
            String accent,
            String secondaryAccent,
            String lightTile,
            String darkTile,
            String redPiece,
            String textSecondary
    ) {
    }

    public record ThemeAssets(
            Image loginBackground,
            Image menuBackground,
            Image tutorialBackground,
            Image gameBackground,
            Image board,
            Image lightTile,
            Image darkTile,
            Image redPiece,
            Image blackPiece,
            Image redKing,
            Image blackKing
    ) {
    }

    @FunctionalInterface
    private interface ImageSupplier {
        Image get();
    }

    private static final String[][] PIECE_TEMPLATE = {
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"A" ,"A" ,"A" ,"A" ,"A" ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"A" ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"."},
            {"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"."},
            {"." ,"." ,"A" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"."},
            {"." ,"A" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"A" ,"."},
            {"." ,"A" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"A" ,"."},
            {"." ,"A" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"A" ,"."},
            {"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"."},
            {"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"."},
            {"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"."},
            {"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"A" ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"A" ,"A" ,"A" ,"A" ,"A" ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."}
    };

    private static final String[][] KING_TEMPLATE = {
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"A" ,"A" ,"A" ,"A" ,"A" ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"A" ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"C" ,"C" ,"D" ,"D" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"."},
            {"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"C" ,"C" ,"D" ,"D" ,"C" ,"C" ,"D" ,"D" ,"C" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"."},
            {"." ,"." ,"A" ,"B" ,"B" ,"B" ,"C" ,"C" ,"D" ,"D" ,"C" ,"C" ,"C" ,"C" ,"D" ,"D" ,"C" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"."},
            {"." ,"A" ,"B" ,"B" ,"B" ,"C" ,"C" ,"D" ,"D" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"D" ,"D" ,"C" ,"B" ,"B" ,"B" ,"B" ,"A" ,"."},
            {"." ,"A" ,"B" ,"B" ,"B" ,"C" ,"C" ,"D" ,"C" ,"C" ,"D" ,"D" ,"D" ,"D" ,"C" ,"C" ,"D" ,"C" ,"B" ,"B" ,"B" ,"B" ,"A" ,"."},
            {"." ,"A" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"D" ,"D" ,"D" ,"D" ,"D" ,"D" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"A" ,"."},
            {"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"D" ,"D" ,"D" ,"D" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"."},
            {"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"."},
            {"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"C" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"."},
            {"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"A" ,"B" ,"B" ,"B" ,"B" ,"B" ,"B" ,"A" ,"A" ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"A" ,"A" ,"A" ,"A" ,"A" ,"A" ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."},
            {"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"." ,"."}
    };
}
