package com.chronicle;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.neoforged.fml.loading.FMLPaths;

/** Настройки оформления (config/chronicle-theme.json). */
public final class Theme {
    public static final class Cfg {
        public int accent = 0;
        public int bg = 0;
        public int opacity = 4;
        public boolean dim = true;
        public boolean replaceAdv = true;
        public boolean replaceStats = true;
        public int advStyle = 0;
        public boolean round = false;
        /** Размер окна статистики/достижений в процентах (70..130). */
        public int uiScale = 100;
    }

    public static final String[] STYLE_KEYS = {"cards", "tree"};

    public static final int[] ACCENTS = {
        0xE6A23C, 0xE5484D, 0x46C37B, 0x4C9AFF, 0xA06BFF, 0x3CC8D8, 0xF06BB0, 0xE8EAED
    };
    public static final String[] ACCENT_KEYS = {
        "amber", "red", "green", "blue", "purple", "cyan", "pink", "white"
    };
    public static final int[] BGS = {0x111317, 0x000000, 0x0F1626, 0x0F1A14, 0x1E1015, 0x1E2024};
    public static final String[] BG_KEYS = {"dark", "black", "navy", "forest", "wine", "gray"};
    public static final int[] OPACITY = {40, 55, 70, 85, 94, 100};

    /** Номера настроек (порядок строк в окне и в списке модов). */
    public static final int S_ACCENT = 0;
    public static final int S_BG = 1;
    public static final int S_OPACITY = 2;
    public static final int S_DIM = 3;
    public static final int S_REPL_ADV = 4;
    public static final int S_REPL_STATS = 5;
    public static final int S_STYLE = 6;
    public static final int S_ROUND = 7;
    public static final int S_SCALE = 8;
    public static final int SETTINGS = 9;

    /** Переключатель вкл/выкл (колесом мыши такие не листаются — только кликом). */
    public static boolean isToggle(int setting) {
        return setting == S_DIM || setting == S_REPL_ADV || setting == S_REPL_STATS || setting == S_ROUND;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Cfg cfg;

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("chronicle-theme.json");
    }

    public static synchronized Cfg cfg() {
        if (cfg == null) {
            cfg = new Cfg();
            Path p = file();
            if (Files.exists(p)) {
                try {
                    Cfg loaded = GSON.fromJson(Files.readString(p, StandardCharsets.UTF_8), Cfg.class);
                    if (loaded != null) {
                        cfg = loaded;
                    }
                } catch (Exception ignored) {
                    // битый файл — остаются значения по умолчанию
                }
            }
            cfg.accent = Math.floorMod(cfg.accent, ACCENTS.length);
            cfg.bg = Math.floorMod(cfg.bg, BGS.length);
            cfg.opacity = Math.max(0, Math.min(OPACITY.length - 1, cfg.opacity));
            cfg.advStyle = Math.floorMod(cfg.advStyle, STYLE_KEYS.length);
            cfg.uiScale = Math.max(70, Math.min(130, cfg.uiScale <= 0 ? 100 : cfg.uiScale));
        }
        return cfg;
    }

    /** Меняет настройку по номеру (константы S_*). */
    public static synchronized void cycle(int setting, int dir) {
        Cfg c = cfg();
        switch (setting) {
            case S_ACCENT -> c.accent = Math.floorMod(c.accent + dir, ACCENTS.length);
            case S_BG -> c.bg = Math.floorMod(c.bg + dir, BGS.length);
            case S_OPACITY -> c.opacity = Math.floorMod(c.opacity + dir, OPACITY.length);
            case S_DIM -> c.dim = !c.dim;
            case S_REPL_ADV -> c.replaceAdv = !c.replaceAdv;
            case S_REPL_STATS -> c.replaceStats = !c.replaceStats;
            case S_STYLE -> c.advStyle = Math.floorMod(c.advStyle + dir, STYLE_KEYS.length);
            case S_ROUND -> c.round = !c.round;
            case S_SCALE -> {
                int v = c.uiScale + (dir >= 0 ? 10 : -10);
                c.uiScale = v > 130 ? 70 : (v < 70 ? 130 : v);
            }
            default -> {
                return;
            }
        }
        try {
            Files.writeString(file(), GSON.toJson(c), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            // не критично
        }
    }

    public static float scale() {
        return cfg().uiScale / 100f;
    }

    public static boolean dim() {
        return cfg().dim;
    }

    public static boolean round() {
        return cfg().round;
    }

    /** Радиус скругления в пикселях: 3 при включённых скруглённых углах, иначе 0. */
    public static int radius() {
        return cfg().round ? 3 : 0;
    }

    private static int mix(int rgb, int to, float t) {
        int r = Math.round(((rgb >> 16) & 255) + (((to >> 16) & 255) - ((rgb >> 16) & 255)) * t);
        int g = Math.round(((rgb >> 8) & 255) + (((to >> 8) & 255) - ((rgb >> 8) & 255)) * t);
        int b = Math.round((rgb & 255) + ((to & 255) - (rgb & 255)) * t);
        return (r << 16) | (g << 8) | b;
    }

    private static int alpha() {
        return Math.round(OPACITY[cfg().opacity] * 255 / 100f);
    }

    public static int accent() {
        return 0xFF000000 | ACCENTS[cfg().accent];
    }

    public static int accentFill() {
        return 0x40000000 | ACCENTS[cfg().accent];
    }

    public static int accentLine() {
        return 0x66000000 | ACCENTS[cfg().accent];
    }

    public static int border() {
        return 0xFF000000 | mix(ACCENTS[cfg().accent], 0x000000, 0.6f);
    }

    /** Цвет фона: f > 0 светлее, f < 0 темнее. */
    public static int shade(float f) {
        int base = BGS[cfg().bg];
        int rgb = f >= 0 ? mix(base, 0xFFFFFF, f) : mix(base, 0x000000, -f);
        return (alpha() << 24) | rgb;
    }
}
