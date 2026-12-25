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
            0xFFEC4899, 0xFFEAB308, 0xFF06B6D4, 0xFFE5E5E5, 0xFF84CC16,
            0xFF14B8A6, 0xFF38BDF8, 0xFF6366F1, 0xFF8B5CF6, 0xFFD946EF,
            0xFFFF2D87, 0xFFBE123C, 0xFFD4A017, 0xFFC2763A, 0xFF94A3B8
    };
    public static final String[] ACCENT_NAMES = {
            "Verde", "Azul", "Roxo", "Vermelho", "Laranja", "Rosa", "Amarelo", "Ciano", "Branco", "Lima",
            "Turquesa", "Azul claro", "Índigo", "Violeta", "Magenta", "Rosa choque", "Vinho", "Dourado", "Bronze", "Cinza"
    };
    public static final int[] TEXT_COLORS = {
            0xFFFFFFFF, 0xFFFFE066, 0xFF67E8F9, 0xFFF9A8D4, 0xFF86EFAC, 0xFFFDBA74,
            0xFFC4B5FD, 0xFF93C5FD, 0xFFFCA5A5, 0xFFBEF264, 0xFF5EEAD4, 0xFFFCD34D,
            0xFFF0ABFC, 0xFFFED7AA, 0xFFD4D4D8, 0xFF6EE7B7, 0xFF7DD3FC, 0xFFFF7AB6,
            0xFFFDA4AF, 0xFFFDE68A
    };
    public static final int BG_COUNT = 28;

    public int accent = 0;
    public int size = 1;       // tamanho do menu: 0 pequeno, 1 medio, 2 grande
    public int textColor = 0;  // cor das letras (indice em TEXT_COLORS)
    public boolean bold = false;
    public boolean welcome = true; // tela "Bem-vindo, meu nobre" ao abrir o menu
    public int sort = 0;       // 0 = A-Z, 1 = Z-A, 2 = ordem original da playlist
    public int[] mkeys = null;        // teclas dos atalhos dentro do menu (codigos GLFW)
    public boolean tutorialDone = false; // tutorial da primeira vez
    public boolean toast = true;      // aviso "Tocando agora" na tela do jogo
    public boolean autoplay = false;  // tocar uma musica ao entrar no jogo
    public long listenSec = 0;        // tempo total ouvido
    public int plays = 0;             // musicas tocadas
    public String lastSong = "";      // ultima musica tocada
    public boolean indep = true; // musica independente do volume-mestre do jogo
    public float volume = 0.7f;
    public boolean shuffle = false;
    public boolean repeat = false;
    public boolean lyrics = true;     // letra sincronizada na tela do jogo
    public boolean lyricsMenu = true; // letra no menu
    public int lyricsPos = 0;         // 0 embaixo, 1 em cima, 2 no meio
    public int lyricsOffsetMs = 0;    // atraso da letra
    public int bg = 0; // -1 = fundo padrao desenhado; 0..12 = imagens

    /** Ordem: pausar, proxima, anterior, mix, loop, favoritar, aleatoria, vol+, vol-, pagina anterior, pagina seguinte. */
    public static int[] defaultKeys() {
        return new int[]{80, 78, 66, 90, 88, 86, 71, 61, 45, 265, 264};
    }

    public int key(int i) {
        return (mkeys != null && mkeys.length == 11) ? mkeys[i] : defaultKeys()[i];
    }

    public void setKey(int i, int code) {
        GlobalKeys.invalidate();
        if (mkeys == null || mkeys.length != 11) mkeys = defaultKeys();
        for (int j = 0; j < mkeys.length; j++) if (j != i && mkeys[j] == code) mkeys[j] = mkeys[i]; // troca
        mkeys[i] = code;
        save();
    }

    private Path file;

    public void load() {
        file = FabricLoader.getInstance().getConfigDir().resolve("meuplayer.json");
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                Config c = GSON.fromJson(r, Config.class);
                if (c != null) {
                    accent = c.accent;
                    bg = c.bg;
                    size = c.size;
                    textColor = c.textColor;
                    bold = c.bold;
                    welcome = c.welcome;
                    sort = c.sort;
                    volume = c.volume;
                    indep = c.indep;
                    toast = c.toast;
                    tutorialDone = c.tutorialDone;
                    mkeys = (c.mkeys != null && c.mkeys.length == 11) ? c.mkeys : null;
                    autoplay = c.autoplay;
                    listenSec = Math.max(0, c.listenSec);
                    plays = Math.max(0, c.plays);
                    lastSong = c.lastSong == null ? "" : c.lastSong;
                    shuffle = c.shuffle;
                    repeat = c.repeat;
                    lyrics = c.lyrics;
                    lyricsMenu = c.lyricsMenu;
                    lyricsPos = c.lyricsPos;
                    lyricsOffsetMs = c.lyricsOffsetMs;
                }
            } catch (Exception ignored) {
            }
        }
        if (accent < 0 || accent >= ACCENTS.length) accent = 0;
        if (bg < -1 || bg >= BG_COUNT) bg = 0;
        if (size < 0 || size > 2) size = 1;
        if (textColor < 0 || textColor >= TEXT_COLORS.length) textColor = 0;
        if (sort < 0 || sort > 2) sort = 0;
        if (lyricsPos < 0 || lyricsPos > 2) lyricsPos = 0;
        lyricsOffsetMs = Math.max(-10000, Math.min(10000, lyricsOffsetMs));
        if (!(volume >= 0f && volume <= 1f)) volume = 0.7f;
        MusicPlayer.INSTANCE.setVolume(volume);
        MusicPlayer.INSTANCE.setShuffle(shuffle);
        MusicPlayer.INSTANCE.setRepeat(repeat);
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
