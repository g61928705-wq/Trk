package com.meuplayer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Preferencias do jogador (cor e fundo do menu), salvas em config/meuplayer.json. */
public class Config {
    public static final Config INSTANCE = new Config();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final int[] ACCENTS = {
            0xFF1DB954, 0xFF3B82F6, 0xFFA855F7, 0xFFEF4444, 0xFFF97316,
            0xFFEC4899, 0xFFEAB308, 0xFF06B6D4, 0xFFE5E5E5
    };
    public static final String[] ACCENT_NAMES = {
            "Verde", "Azul", "Roxo", "Vermelho", "Laranja", "Rosa", "Amarelo", "Ciano", "Branco"
    };
    public static final int BG_COUNT = 13;

    public int accent = 0;
    public int bg = 0; // -1 = fundo padrao desenhado; 0..12 = imagens

    private Path file;

    public void load() {
        file = FabricLoader.getInstance().getConfigDir().resolve("meuplayer.json");
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                Config c = GSON.fromJson(r, Config.class);
                if (c != null) {
                    accent = c.accent;
                    bg = c.bg;
                }
            } catch (Exception ignored) {
            }
        }
        if (accent < 0 || accent >= ACCENTS.length) accent = 0;
        if (bg < -1 || bg >= BG_COUNT) bg = 0;
    }

    /** Preferencias da conta logada (se tiver) valem mais que as gerais. */
    public void applyAccount(Accounts.Acc a) {
        if (a == null) return;
        accent = Math.max(0, Math.min(a.accent, ACCENTS.length - 1));
        bg = Math.max(-1, Math.min(a.bg, BG_COUNT - 1));
    }

    public void save() {
        if (file == null) return;
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            GSON.toJson(this, w);
        } catch (Exception ignored) {
        }
        Accounts.INSTANCE.savePrefs(accent, bg);
    }

    public int accentColor() {
        return ACCENTS[Math.max(0, Math.min(accent, ACCENTS.length - 1))];
    }
}
