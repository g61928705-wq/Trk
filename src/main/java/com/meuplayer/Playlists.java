package com.meuplayer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Playlists salvas em musicas/playlists.json (nome -> lista de arquivos .ogg). */
public class Playlists {
    public static final Playlists INSTANCE = new Playlists();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Map<String, List<String>> map = new LinkedHashMap<>();
    private final Map<String, List<String>> trash = new LinkedHashMap<>();
    private Path file;
    private Path folder;

    private Path trashFile() {
        return file == null ? null : file.resolveSibling(file.getFileName() + ".lixeira");
    }

    private void loadTrash() {
        trash.clear();
        Path tf = trashFile();
        if (tf == null || !Files.exists(tf)) return;
        try (Reader r = Files.newBufferedReader(tf, StandardCharsets.UTF_8)) {
            Map<String, List<String>> m = GSON.fromJson(r, new TypeToken<LinkedHashMap<String, List<String>>>() {
            }.getType());
            if (m != null) trash.putAll(m);
        } catch (Exception ignored) {
        }
    }

    private void saveTrash() {
        Path tf = trashFile();
        if (tf == null) return;
        try (Writer w = Files.newBufferedWriter(tf, StandardCharsets.UTF_8)) {
            GSON.toJson(trash, w);
        } catch (IOException ignored) {
        }
    }

    /**
     * Traz de volta as playlists apagadas (guardadas na lixeira) e tambem as que vem no mod
     * e estao faltando (ex: "Pra lembrar dela"). Devolve os nomes restaurados.
     */
    public List<String> restore() {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : new ArrayList<>(trash.entrySet())) {
            if (!map.containsKey(e.getKey())) {
                map.put(e.getKey(), new ArrayList<>(e.getValue()));
                out.add(e.getKey());
            }
        }
        trash.clear();
        saveTrash();
        try (Reader r = new java.io.InputStreamReader(
                Playlists.class.getResourceAsStream("/assets/meuplayer/playlists.json"), StandardCharsets.UTF_8)) {
            Map<String, List<String>> b = GSON.fromJson(r, new TypeToken<LinkedHashMap<String, List<String>>>() {
            }.getType());
            if (b != null) {
                for (Map.Entry<String, List<String>> e : b.entrySet()) {
                    if (!map.containsKey(e.getKey())) {
                        map.put(e.getKey(), new ArrayList<>(e.getValue()));
                        out.add(e.getKey());
                    }
                }
            }
        } catch (Exception ignored) {
        }
        if (!out.isEmpty()) save();
        return out;
    }

    public void load(Path folder) {
        this.folder = folder;
        switchUser(Accounts.INSTANCE.currentName());
    }

    /** Cada conta tem o proprio arquivo de playlists; sem conta (convidado) usa o playlists.json. */
    public void switchUser(String user) {
        if (folder == null) return;
        String fn = user == null ? "playlists.json"
                : "playlists_" + user.toLowerCase(java.util.Locale.ROOT) + ".json";
        file = folder.resolve(fn);
        map.clear();
        // primeira conta criada herda as playlists que o jogador ja tinha
        Path legacy = folder.resolve("playlists.json");
        if (user != null && !Files.exists(file) && Accounts.INSTANCE.count() <= 1 && Files.exists(legacy)) {
            try {
                Files.copy(legacy, file);
            } catch (Exception ignored) {
            }
        }
        if (!Files.exists(file)) {
            // primeira vez: copia as playlists que vem dentro do mod
            try (java.io.InputStream in = Playlists.class.getResourceAsStream("/assets/meuplayer/playlists.json")) {
                if (in != null) Files.copy(in, file);
            } catch (Exception ignored) {
            }
        }
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                Map<String, List<String>> m = GSON.fromJson(r, new TypeToken<LinkedHashMap<String, List<String>>>() {
                }.getType());
                if (m != null) map.putAll(m);
            } catch (Exception ignored) {
            }
        }
        loadTrash();
        mergeNewBundled();
        mergeBundled("Se tá triste escuta essas", ".seed3");
        addMissing("Se tá triste escuta essas", ".seed4");
        if (map.isEmpty()) map.put("Favoritas", new ArrayList<>());
    }

    /** Playlists novas que vem no mod (ex: "Pra lembrar dela") entram uma unica vez em quem ja tinha arquivo. */
    private void mergeNewBundled() {
        if (file == null) return;
        Path marker = file.resolveSibling(file.getFileName() + ".seed2");
        if (Files.exists(marker)) return;
        try (Reader r = new java.io.InputStreamReader(
                Playlists.class.getResourceAsStream("/assets/meuplayer/playlists.json"), StandardCharsets.UTF_8)) {
            Map<String, List<String>> b = GSON.fromJson(r, new TypeToken<LinkedHashMap<String, List<String>>>() {
            }.getType());
            if (b != null && b.containsKey("Pra lembrar dela") && !map.containsKey("Pra lembrar dela")) {
                map.put("Pra lembrar dela", new ArrayList<>(b.get("Pra lembrar dela")));
                save();
            }
            Files.writeString(marker, "ok");
        } catch (Exception ignored) {
        }
    }

    private void mergeBundled(String name, String markerExt) {
        if (file == null) return;
        Path marker = file.resolveSibling(file.getFileName() + markerExt);
        if (Files.exists(marker)) return;
        try (Reader r = new java.io.InputStreamReader(
                Playlists.class.getResourceAsStream("/assets/meuplayer/playlists.json"), StandardCharsets.UTF_8)) {
            Map<String, List<String>> b = GSON.fromJson(r, new TypeToken<LinkedHashMap<String, List<String>>>() {
            }.getType());
            if (b != null && b.containsKey(name) && !map.containsKey(name)) {
                map.put(name, new ArrayList<>(b.get(name)));
                save();
            }
            Files.writeString(marker, "ok");
        } catch (Exception ignored) {
        }
    }

    /** Musicas novas de uma playlist que vem no mod entram uma unica vez na playlist de quem ja tinha. */
    private void addMissing(String name, String markerExt) {
        if (file == null) return;
        Path marker = file.resolveSibling(file.getFileName() + markerExt);
        if (Files.exists(marker)) return;
        try (Reader r = new java.io.InputStreamReader(
                Playlists.class.getResourceAsStream("/assets/meuplayer/playlists.json"), StandardCharsets.UTF_8)) {
            Map<String, List<String>> b = GSON.fromJson(r, new TypeToken<LinkedHashMap<String, List<String>>>() {
            }.getType());
            List<String> mine = map.get(name);
            if (b != null && b.containsKey(name) && mine != null) {
                boolean ch = false;
                for (String f : b.get(name)) {
                    if (!mine.contains(f)) {
                        mine.add(f);
                        ch = true;
                    }
                }
                if (ch) save();
            }
            Files.writeString(marker, "ok");
        } catch (Exception ignored) {
        }
    }

    public void save() {
        if (file == null) return;
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            GSON.toJson(map, w);
        } catch (IOException ignored) {
        }
    }

    public List<String> names() {
        return new ArrayList<>(map.keySet());
    }

    public List<String> songs(String name) {
        List<String> l = map.get(name);
        return l == null ? new ArrayList<>() : l;
    }

    public boolean add(String name, String fileName) {
        List<String> l = map.computeIfAbsent(name, k -> new ArrayList<>());
        if (l.contains(fileName)) return false;
        l.add(fileName);
        save();
        return true;
    }

    public void remove(String name, String fileName) {
        List<String> l = map.get(name);
        if (l != null && l.remove(fileName)) save();
    }

    public String create() {
        int n = 1;
        while (map.containsKey("Playlist " + n)) n++;
        String name = "Playlist " + n;
        map.put(name, new ArrayList<>());
        save();
        return name;
    }

    public void delete(String name) {
        List<String> old = map.remove(name);
        if (old != null) {
            trash.put(name, old); // vai para a lixeira: da para restaurar depois
            saveTrash();
            save();
        }
    }
}
