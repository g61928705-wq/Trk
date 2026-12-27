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
}
