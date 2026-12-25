package com.meuplayer;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Letras sincronizadas. A letra de cada musica e buscada no LRCLIB (lrclib.net) pelo nome do arquivo
 * (so o nome da musica e enviado), guardada em config/meuplayer_lyrics e mostrada na tela do jogo
 * e no menu. Tambem aceita um arquivo .lrc com o mesmo nome da musica na pasta musicas.
 * Ideia inspirada no mod LyricsPlus (por FRK, licenca MIT).
 */
public final class Lyrics {
    public static final Lyrics INSTANCE = new Lyrics();

    private static final class Line {
        final long ms;
        final String text;

        Line(long ms, String text) {
            this.ms = ms;
            this.text = text;
        }
    }

    public enum Status {NONE, SEARCHING, FOUND, MISSING}

    private volatile Status status = Status.NONE;
    private volatile List<Line> lines = Collections.emptyList();
    private volatile String forTrack = "";
    private String requested = "";
    private boolean hudDone = false;

    private float posSec;
    private long posAt;
    private boolean paused;

    private int lastIdx = -1;
    private long changeAt;

    private final ExecutorService pool = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "meuplayer-letras");
        t.setDaemon(true);
        return t;
    });
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();

    // ---------------------------------------------------------------- ponte com o mod LyricsPlus (o de verdade)

    private static final boolean REAL = FabricLoader.getInstance().isModLoaded("lyricsplus");
    private int bridgeTick = 0;
    private String bridgeTrack = "";
    private String bTitle = "", bArtist = "";

    /** true se o mod LyricsPlus esta instalado: ai ele mostra a letra, com o menu dele. */
    public static boolean realMod() {
        return REAL;
    }

    private void bridge(MusicPlayer p, Path cur) {
        if (!REAL || ++bridgeTick < 10) return;
        bridgeTick = 0;
        String name = cur.getFileName().toString();
        if (!name.equals(bridgeTrack)) {
            bridgeTrack = name;
            String c = clean(name);
            int d = c.indexOf(" - ");
            if (d > 0) {
                bArtist = c.substring(0, d).trim();
                bTitle = c.substring(d + 3).trim();
            } else {
                bArtist = "";
                bTitle = c;
            }
        }
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("title", bTitle);
        o.addProperty("artist", bArtist);
        o.addProperty("album", "");
        o.addProperty("durationMs", (long) (p.getLengthSeconds() * 1000));
        o.addProperty("positionMs", (long) (p.getPositionSeconds() * 1000));
        o.addProperty("isPlaying", !p.isPaused());
        final String body = o.toString();
        pool.submit(() -> {
            try {
                HttpRequest r = HttpRequest.newBuilder(URI.create("http://127.0.0.1:8974/update"))
                        .timeout(Duration.ofSeconds(2))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build();
                http.send(r, HttpResponse.BodyHandlers.discarding());
            } catch (Throwable ignored) {
            }
        });
    }

    public Status status() {
        return status;
    }

    public int lineCount() {
        return lines.size();
    }

    // ---------------------------------------------------------------- tick

    public void tick(Minecraft mc) {
        if (!hudDone) {
            hudDone = true;
            try {
                HudRenderCallback.EVENT.register((g, dt) -> hud(g));
            } catch (Throwable ignored) {
            }
        }
        MusicPlayer p = MusicPlayer.INSTANCE;
        Path cur = p.isActive() ? p.getCurrentPath() : null;
        if (cur == null) return;
        bridge(p, cur);
        if (REAL) return; // o LyricsPlus cuida de tudo
        posSec = p.getPositionSeconds();
        posAt = System.nanoTime();
        paused = p.isPaused();
        String name = cur.getFileName().toString();
        if (!name.equals(requested) && p.getLengthSeconds() > 1f) {
            requested = name;
            lines = Collections.emptyList();
            lastIdx = -1;
            if (!Config.INSTANCE.lyrics && !Config.INSTANCE.lyricsMenu) {
                status = Status.NONE;
                return;
            }
            load(cur, p.getLengthSeconds(), false);
        }
    }

    /** Se ligou a letra no meio da musica e ainda nao buscou. */
    public void refetchIfNeeded() {
        if (status == Status.NONE) {
            requested = "";
        }
    }

    /** Busca de novo (ignora o que ficou guardado). */
    public void refetch() {
        MusicPlayer p = MusicPlayer.INSTANCE;
        Path cur = p.getCurrentPath();
        if (cur == null) return;
        requested = cur.getFileName().toString();
        lines = Collections.emptyList();
        lastIdx = -1;
        load(cur, p.getLengthSeconds(), true);
    }

    private void load(Path song, float length, boolean force) {
        status = Status.SEARCHING;
        final String name = song.getFileName().toString();
        forTrack = name;
        pool.submit(() -> {
            try {
                List<Line> got = null;
                Path cacheDir = FabricLoader.getInstance().getConfigDir().resolve("meuplayer_lyrics");
                String key = sha1(name);
                Path cache = cacheDir.resolve(key + ".lrc");
                Path none = cacheDir.resolve(key + ".none");
                Path mine = song.resolveSibling(stripExt(name) + ".lrc");
                if (Files.exists(mine)) got = parse(Files.readString(mine, StandardCharsets.UTF_8));
                if (!force && (got == null || got.isEmpty()) && Files.exists(cache)) {
                    got = parse(Files.readString(cache, StandardCharsets.UTF_8));
                }
                if (force) {
                    Files.deleteIfExists(cache);
                    Files.deleteIfExists(none);
                }
                boolean recentMiss = false;
                if (!force && Files.exists(none)) {
                    long age = System.currentTimeMillis() - Files.getLastModifiedTime(none).toMillis();
                    recentMiss = age < 7L * 24 * 3600 * 1000;
                }
                if ((got == null || got.isEmpty()) && !recentMiss) {
                    String lrc = fetch(name, length);
                    Files.createDirectories(cacheDir);
                    if (lrc != null) {
                        Files.writeString(cache, lrc, StandardCharsets.UTF_8);
                        got = parse(lrc);
                    } else {
                        Files.writeString(none, "x", StandardCharsets.UTF_8);
                    }
                }
                if (!name.equals(requested)) return; // a musica ja mudou
                if (got != null && !got.isEmpty()) {
                    lines = got;
                    status = Status.FOUND;
                } else {
                    status = Status.MISSING;
                }
            } catch (Throwable t) {
                if (name.equals(requested)) status = Status.MISSING;
            }
        });
    }

    // ---------------------------------------------------------------- busca (LRCLIB)

    private static String stripExt(String n) {
        int i = n.lastIndexOf('.');
        return i > 0 ? n.substring(0, i) : n;
    }

    private static String sha1(String s) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-1").digest(s.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) sb.append(String.format("%02x", d[i]));
        return sb.toString();
    }

    /** Tira numero do comeco, "Prod. ...", "Videoclipe", "Visualizer", parenteses etc. */
    static String clean(String file) {
        String s = stripExt(file);
        s = s.replaceAll("\\(.*?\\)|\\[.*?\\]", " ");
        s = s.replaceAll("(?i)\\bprod\\b.*$", " ");
        s = s.replaceAll("(?i)\\b(videoclipe|visualizer|clipe oficial|video oficial|v[ií]deo oficial|official video|official audio|audio oficial|áudio oficial|lyric video|letra|speed up|slowed|reverb)\\b", " ");
        s = s.replaceAll("^\\s*\\d+[\\s.\\-–]+", "");
        s = s.replaceAll("[_]+", " ").replaceAll("\\s+", " ").trim();
        return s;
    }

    private static Set<String> tokens(String s) {
        Set<String> out = new HashSet<>();
        for (String w : s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N} ]", " ").split("\\s+")) {
            if (w.length() >= 3) out.add(w);
        }
        return out;
    }

    private String get(String url) throws Exception {
        HttpRequest r = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "ModMusica (https://github.com/g61928705-wq/Trk)")
                .GET().build();
        HttpResponse<String> resp = http.send(r, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return resp.statusCode() == 200 ? resp.body() : null;
    }

    private String fetch(String fileName, float length) {
        String cleaned = clean(fileName);
        if (cleaned.isEmpty()) return null;
        List<String> queries = new ArrayList<>();
        queries.add(cleaned.replace(" - ", " "));
        int dash = cleaned.indexOf(" - ");
        if (dash > 0) {
            queries.add(cleaned.substring(0, dash));
            String after = cleaned.substring(dash + 3);
            if (!after.isBlank()) queries.add(after);
        }
        Set<String> want = tokens(cleaned);
        String best = null;
        double bestScore = -1;
        for (String q : queries) {
            try {
                String body = get("https://lrclib.net/api/search?q=" + URLEncoder.encode(q, StandardCharsets.UTF_8));
                if (body == null) continue;
                JsonElement root = JsonParser.parseString(body);
                if (!root.isJsonArray()) continue;
                JsonArray arr = root.getAsJsonArray();
                for (JsonElement e : arr) {
                    var o = e.getAsJsonObject();
                    if (!o.has("syncedLyrics") || o.get("syncedLyrics").isJsonNull()) continue;
                    String synced = o.get("syncedLyrics").getAsString();
                    if (synced.isBlank()) continue;
                    double dur = o.has("duration") && !o.get("duration").isJsonNull() ? o.get("duration").getAsDouble() : -1;
                    double diff = dur < 0 ? 99 : Math.abs(dur - length);
                    if (diff > 7) continue;
                    String hit = (o.has("trackName") && !o.get("trackName").isJsonNull() ? o.get("trackName").getAsString() : "")
                            + " " + (o.has("artistName") && !o.get("artistName").isJsonNull() ? o.get("artistName").getAsString() : "");
                    Set<String> have = tokens(hit);
                    int common = 0;
                    for (String t : want) if (have.contains(t)) common++;
                    double overlap = want.isEmpty() ? 0 : (double) common / want.size();
                    if (overlap < 0.4) continue;
                    double score = overlap - diff * 0.03;
                    if (score > bestScore) {
                        bestScore = score;
                        best = synced;
                    }
                }
                if (best != null && bestScore > 0.6) break;
            } catch (Throwable ignored) {
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- .lrc

    static List<Line> parse(String text) {
        List<Line> out = new ArrayList<>();
        for (String raw : text.split("\\r?\\n")) {
            String s = raw.trim();
            List<Long> times = new ArrayList<>();
            while (s.startsWith("[")) {
                int end = s.indexOf(']');
                if (end < 0) break;
                String tag = s.substring(1, end);
                Long t = time(tag);
                if (t == null) {
                    times.clear();
                    s = "";
                    break;
                }
                times.add(t);
                s = s.substring(end + 1).trim();
            }
            for (long t : times) out.add(new Line(t, s));
        }
        out.sort((a, b) -> Long.compare(a.ms, b.ms));
        return out;
    }

    private static Long time(String tag) {
        try {
            int c = tag.indexOf(':');
            if (c <= 0) return null;
            int min = Integer.parseInt(tag.substring(0, c).trim());
            double sec = Double.parseDouble(tag.substring(c + 1).trim());
            return (long) (min * 60000L + sec * 1000);
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- linha atual

    private int indexAt(List<Line> l, long ms) {
        int lo = 0, hi = l.size() - 1, ans = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (l.get(mid).ms <= ms) {
                ans = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return ans;
    }

    private long nowMs() {
        float s = posSec;
        if (!paused) s += (System.nanoTime() - posAt) / 1_000_000_000f;
        return (long) (s * 1000) + Config.INSTANCE.lyricsOffsetMs;
    }

    /** Linha atual, para mostrar no menu (ou null). */
    public String menuLine() {
        if (!Config.INSTANCE.lyricsMenu || status != Status.FOUND) return null;
        List<Line> l = lines;
        int i = indexAt(l, nowMs());
        if (i < 0) return null;
        String t = l.get(i).text;
        return t.isBlank() ? "♪" : t;
    }

    private String fit(Minecraft mc, String s, int max) {
        if (mc.font.width(s) <= max) return s;
        while (s.length() > 1 && mc.font.width(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    // ---------------------------------------------------------------- HUD

    private List<Line> cacheList;
    private int cacheIdx = -2, cacheMax = -1, cacheCw, cacheNw;
    private String cacheCur = "", cacheNext = "";
    private Component cacheCurC;

    private void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.INSTANCE.lyrics || status != Status.FOUND || mc.player == null || mc.options.hideGui) return;
        if (mc.screen instanceof MusicScreen) return;
        MusicPlayer p = MusicPlayer.INSTANCE;
        if (!p.isActive() || p.isPaused()) return;
        List<Line> l = lines;
        int idx = indexAt(l, nowMs());
        long now = System.currentTimeMillis();
        if (idx != lastIdx) {
            lastIdx = idx;
            changeAt = now;
        }
        if (idx < 0) return;
        String cur = l.get(idx).text;
        String next = idx + 1 < l.size() ? l.get(idx + 1).text : "";
        if (cur.isBlank() && next.isBlank()) return;
        if (cur.isBlank()) cur = "♪";
        int w = g.guiWidth(), h = g.guiHeight();
        int max = (int) (w * 0.8f);
        if (cacheList != l || cacheIdx != idx || cacheMax != max) {
            cacheList = l;
            cacheIdx = idx;
            cacheMax = max;
            cacheCur = fit(mc, cur, max);
            cacheNext = fit(mc, next, max);
            cacheCurC = Component.literal(cacheCur).withStyle(net.minecraft.ChatFormatting.BOLD);
            cacheCw = mc.font.width(cacheCurC);
            cacheNw = mc.font.width(cacheNext);
        }
        next = cacheNext;
        float a = Math.min(1f, (now - changeAt) / 220f);
        int pos = Config.INSTANCE.lyricsPos;
        int y = pos == 1 ? 26 : pos == 2 ? h / 2 + 34 : h - 84;
        int accent = Config.INSTANCE.accentColor() & 0xFFFFFF;
        Component curC = cacheCurC;
        int cw = cacheCw;
        int nw = cacheNw;
        int bw = Math.max(cw, nw) + 16;
        int bh = next.isBlank() ? 14 : 25;
        g.fill(w / 2 - bw / 2, y - 3, w / 2 + bw / 2, y - 3 + bh, ((int) (0x80 * a) << 24));
        g.fill(w / 2 - bw / 2, y - 3, w / 2 - bw / 2 + 2, y - 3 + bh, ((int) (0xFF * a) << 24) | accent);
        int ca = Math.max(4, (int) (255 * a)) << 24;
        g.drawString(mc.font, curC, w / 2 - cw / 2, y + (int) ((1f - a) * 3), ca | 0xFFFFFF);
        if (!next.isBlank()) {
            int na = Math.max(4, (int) (170 * a)) << 24;
            g.drawString(mc.font, next, w / 2 - nw / 2, y + 12, na | 0xB8B8B8);
        }
    }
}
