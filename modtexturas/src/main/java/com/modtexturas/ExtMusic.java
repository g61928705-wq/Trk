package com.modtexturas;

import java.lang.reflect.Method;
import java.nio.file.Path;

/** Liga as dancas ao Mod Musica (se estiver instalado), por reflexao. */
final class ExtMusic {
    private ExtMusic() {
    }

    private static Object inst;
    private static Method mActive, mPaused, mToggle, mRandom, mPath, mPos, mLen, mSeek;
    private static boolean tried, ok;

    private static boolean init() {
        if (tried) return ok;
        tried = true;
        try {
            Class<?> c = Class.forName("com.meuplayer.MusicPlayer");
            inst = c.getField("INSTANCE").get(null);
            mActive = c.getMethod("isActive");
            mPaused = c.getMethod("isPaused");
            mToggle = c.getMethod("togglePause");
            mRandom = c.getMethod("playRandom");
            mPath = c.getMethod("getCurrentPath");
            mPos = c.getMethod("getPositionSeconds");
            mLen = c.getMethod("getLengthSeconds");
            mSeek = c.getMethod("seek", float.class);
            ok = true;
        } catch (Throwable t) {
            ok = false;
        }
        return ok;
    }

    static boolean available() {
        return init();
    }

    static boolean playing() {
        try {
            return init() && (Boolean) mActive.invoke(inst) && !(Boolean) mPaused.invoke(inst);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Garante que uma musica do Mod Musica esteja tocando (toca uma aleatoria se nada estiver). */
    static void ensurePlaying() {
        try {
            if (!init()) return;
            boolean active = (Boolean) mActive.invoke(inst);
            if (!active) mRandom.invoke(inst);
            else if ((Boolean) mPaused.invoke(inst)) mToggle.invoke(inst);
        } catch (Throwable ignored) {
        }
    }

    static Path path() {
        try {
            return init() ? (Path) mPath.invoke(inst) : null;
        } catch (Throwable t) {
            return null;
        }
    }

    static float position() {
        try {
            return init() ? (Float) mPos.invoke(inst) : 0f;
        } catch (Throwable t) {
            return 0f;
        }
    }

    static float length() {
        try {
            if (!init()) return 0f;
            Object v = mLen.invoke(inst);
            return ((Number) v).floatValue();
        } catch (Throwable t) {
            return 0f;
        }
    }

    static void seek(float sec) {
        try {
            if (init()) mSeek.invoke(inst, sec);
        } catch (Throwable ignored) {
        }
    }

    private static boolean prevRepeat, repeatSaved, special;

    /** Procura um .ogg com esse trecho no nome nas pastas de musica do usuario. */
    static Path findFile(String part) {
        java.util.List<Path> dirs = new java.util.ArrayList<>();
        try {
            if (init()) {
                Object f = inst.getClass().getMethod("getFolder").invoke(inst);
                if (f instanceof Path pp) dirs.add(pp);
            }
        } catch (Throwable ignored) {
        }
        try {
            Path gd = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
            dirs.add(gd.resolve("musicas"));
            dirs.add(gd.resolve("trkmods").resolve("musicas"));
            dirs.add(gd);
        } catch (Throwable ignored) {
        }
        String home = System.getProperty("user.home");
        if (home != null) {
            dirs.add(java.nio.file.Paths.get(home, ".trkmods"));
            dirs.add(java.nio.file.Paths.get(home, "Music"));
        }
        for (String a : new String[]{"/storage/emulated/0/games/TrkMods", "/storage/emulated/0/Music", "/storage/emulated/0/Download"}) {
            Path pa = java.nio.file.Paths.get(a);
            if (java.nio.file.Files.isDirectory(pa)) dirs.add(pa);
        }
        for (Path dir : dirs) {
            try (java.util.stream.Stream<Path> st = java.nio.file.Files.walk(dir, 2)) {
                java.util.Optional<Path> hit = st.filter(x -> {
                    String n = String.valueOf(x.getFileName()).toLowerCase();
                    return n.endsWith(".ogg") && n.contains(part);
                }).findFirst();
                if (hit.isPresent()) return hit.get();
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    static boolean playFile(Path p) {
        try {
            if (!init()) return false;
            Class<?> c = inst.getClass();
            if (!repeatSaved) {
                prevRepeat = (Boolean) c.getMethod("isRepeat").invoke(inst);
                repeatSaved = true;
            }
            c.getMethod("setRepeat", boolean.class).invoke(inst, true);
            c.getMethod("playQueue", java.util.List.class, int.class).invoke(inst, java.util.List.of(p), 0);
            special = true;
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static void stopSpecial() {
        if (!special) return;
        special = false;
        try {
            if (!init()) return;
            if (repeatSaved) inst.getClass().getMethod("setRepeat", boolean.class).invoke(inst, prevRepeat);
            repeatSaved = false;
            if ((Boolean) mActive.invoke(inst) && !(Boolean) mPaused.invoke(inst)) mToggle.invoke(inst);
        } catch (Throwable ignored) {
        }
    }
}
