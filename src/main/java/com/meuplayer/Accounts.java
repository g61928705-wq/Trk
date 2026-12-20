package com.meuplayer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Contas locais do mod (ficam so neste computador, em config/meuplayer_contas.json).
 * A senha nunca e salva: so um hash PBKDF2 com sal. Cada conta tem suas playlists, cor e fundo.
 */
public class Accounts {
    public static final Accounts INSTANCE = new Accounts();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int ITER = 100_000;

    public static class Acc {
        public String name;
        public String salt;
        public String hash;
        public int accent = 0;
        public int bg = 0;
    }

    private static class Data {
        List<Acc> users = new ArrayList<>();
        String last = null; // conta que fica logada ao reabrir o jogo
    }

    private Data data = new Data();
    private Path file;
    private Acc current = null;
    private boolean guest = false;

    public void load() {
        file = FabricLoader.getInstance().getConfigDir().resolve("meuplayer_contas.json");
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                Data d = GSON.fromJson(r, Data.class);
                if (d != null && d.users != null) data = d;
            } catch (Exception ignored) {
            }
        }
        if (data.last != null) current = find(data.last);
    }

    private void save() {
        if (file == null) return;
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            GSON.toJson(data, w);
        } catch (Exception ignored) {
        }
    }

    private Acc find(String name) {
        if (name == null) return null;
        for (Acc a : data.users) if (a.name.equalsIgnoreCase(name)) return a;
        return null;
    }

    /** Nome da conta logada, ou null (convidado / ninguem logado). */
    public String currentName() {
        return current == null ? null : current.name;
    }

    public Acc currentAcc() {
        return current;
    }

    public boolean isLoggedIn() {
        return current != null;
    }

    /** Precisa mostrar a tela de login? */
    public boolean needsAuth() {
        return current == null && !guest;
    }

    public int count() {
        return data.users.size();
    }

    private static String hash(String pass, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(pass.toCharArray(), salt, ITER, 256);
        byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        return Base64.getEncoder().encodeToString(h);
    }

    /** Cria a conta e ja entra nela. Devolve a mensagem de erro, ou null se deu certo. */
    public String register(String name, String pass, String pass2) {
        name = name == null ? "" : name.trim();
        if (name.length() < 3 || name.length() > 16) return "Usuário: de 3 a 16 caracteres.";
        if (!name.matches("[A-Za-z0-9_.-]+")) return "Usuário: só letras, números, _ . -";
        if (pass == null || pass.length() < 4) return "Senha: mínimo 4 caracteres.";
        if (!pass.equals(pass2)) return "As senhas não são iguais.";
        if (find(name) != null) return "Esse usuário já existe.";
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            Acc a = new Acc();
            a.name = name;
            a.salt = Base64.getEncoder().encodeToString(salt);
            a.hash = hash(pass, salt);
            a.accent = Config.INSTANCE.accent;
            a.bg = Config.INSTANCE.bg;
            data.users.add(a);
            enter(a);
            return null;
        } catch (Exception e) {
            return "Erro ao criar a conta.";
        }
    }

    /** Entra numa conta. Devolve a mensagem de erro, ou null se deu certo. */
    public String login(String name, String pass) {
        Acc a = find(name == null ? "" : name.trim());
        if (a == null || pass == null) return "Usuário ou senha incorretos.";
        try {
            byte[] salt = Base64.getDecoder().decode(a.salt);
            byte[] got = Base64.getDecoder().decode(hash(pass, salt));
            byte[] want = Base64.getDecoder().decode(a.hash);
            if (!MessageDigest.isEqual(got, want)) return "Usuário ou senha incorretos.";
        } catch (Exception e) {
            return "Erro ao entrar.";
        }
        enter(a);
        return null;
    }

    private void enter(Acc a) {
        current = a;
        guest = false;
        data.last = a.name;
        save();
        Config.INSTANCE.accent = Math.max(0, Math.min(a.accent, Config.ACCENTS.length - 1));
        Config.INSTANCE.bg = Math.max(-1, Math.min(a.bg, Config.BG_COUNT - 1));
        Playlists.INSTANCE.switchUser(a.name);
    }

    public void logout() {
        current = null;
        guest = false;
        data.last = null;
        save();
        Playlists.INSTANCE.switchUser(null);
    }

    public void continueAsGuest() {
        current = null;
        guest = true;
        Playlists.INSTANCE.switchUser(null);
    }

    /** Chamado quando o jogador muda cor/fundo: guarda na conta. */
    public void savePrefs(int accent, int bg) {
        if (current == null) return;
        current.accent = accent;
        current.bg = bg;
        save();
    }
}
