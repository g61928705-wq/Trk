package com.modtexturas;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Guarda as configuracoes tambem fora da pasta do jogo (pra nao perder ao trocar de versao/instancia).
 * Escreve na pasta config e em copias compartilhadas; ao ler, usa o arquivo mais novo.
 */
final class Persist {
    private Persist() {
    }

    private static List<Path> extras;

    private static synchronized List<Path> extras() {
        if (extras != null) return extras;
        List<Path> l = new ArrayList<>();
        String[] cand = {System.getProperty("user.home", "") + "/.trkmods", "/storage/emulated/0/games/TrkMods", "/sdcard/games/TrkMods"};
        for (String c : cand) {
            try {
                if (c.startsWith("/.") || c.isEmpty()) continue;
                if ((c.startsWith("/storage") || c.startsWith("/sdcard")) && !Files.isDirectory(Paths.get("/storage/emulated/0")) && !Files.isDirectory(Paths.get("/sdcard"))) continue;
                Path d = Paths.get(c);
                Files.createDirectories(d);
                if (Files.isWritable(d)) l.add(d);
            } catch (Throwable ignored) {
            }
        }
        extras = l;
        return l;
    }

    private static Path best(Path primary) {
        Path best = Files.exists(primary) ? primary : null;
        long bt = best == null ? -1 : mtime(best);
        for (Path d : extras()) {
            Path c = d.resolve(primary.getFileName().toString());
            if (Files.exists(c) && mtime(c) > bt) {
                best = c;
                bt = mtime(c);
            }
        }
        return best;
    }

    private static long mtime(Path p) {
        try {
            return Files.getLastModifiedTime(p).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }

    static boolean exists(Path primary) {
        return best(primary) != null;
    }

    /** Le o arquivo mais novo entre a pasta config e as copias; null se nao existir. */
    static String read(Path primary) {
        Path b = best(primary);
        if (b == null) return null;
        try {
            return Files.readString(b, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    static void write(Path primary, String text) {
        try {
            Files.createDirectories(primary.getParent());
            Files.writeString(primary, text, StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
        }
        for (Path d : extras()) {
            try {
                Files.writeString(d.resolve(primary.getFileName().toString()), text, StandardCharsets.UTF_8);
            } catch (Throwable ignored) {
            }
        }
    }
}
