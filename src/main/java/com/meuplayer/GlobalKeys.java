package com.meuplayer;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import com.mojang.blaze3d.platform.InputConstants;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/**
 * Teclas do Mod Musica FORA do menu (jogando). Usa as mesmas teclas da aba "Teclas" do menu
 * (pausar, proxima, anterior, mix, loop, favoritar, aleatoria, volume + e -).
 * Uma tecla que ja e usada por outro controle do jogo (andar, pular...) nao dispara aqui,
 * pra nao atrapalhar; dentro do menu ela continua funcionando.
 */
public final class GlobalKeys {
    private GlobalKeys() {
    }

    private static final boolean[] held = new boolean[11];
    private static Set<String> taken = new HashSet<>();
    private static final int[] codes = new int[11];
    private static final boolean[] blocked = new boolean[11];
    private static int refresh = 0;

    /** Chame quando uma tecla mudar, pra ler as teclas de novo. */
    public static void invalidate() {
        refresh = 0;
    }

    private static void msg(Minecraft mc, String s) {
        if (mc.gui != null) mc.gui.setOverlayMessage(Component.literal("♪ " + s), false);
    }

    private static void refreshTaken(Minecraft mc) {
        Set<String> t = new HashSet<>();
        try {
            for (KeyMapping km : mc.options.keyMappings) {
                if (km.getName().startsWith("key.meuplayer")) continue;
                t.add(km.saveString());
            }
        } catch (Throwable ignored) {
        }
        taken = t;
        Config cf = Config.INSTANCE;
        for (int i = 0; i < codes.length; i++) {
            codes[i] = i < 9 ? cf.key(i) : (i == 9 ? GLFW.GLFW_KEY_KP_ADD : GLFW.GLFW_KEY_KP_SUBTRACT);
            boolean b = false;
            try {
                b = t.contains(InputConstants.Type.KEYSYM.getOrCreate(codes[i]).getName());
            } catch (Throwable ignored) {
            }
            blocked[i] = b;
        }
    }

    public static void tick(Minecraft mc) {
        try {
            Lyrics.INSTANCE.tick(mc);
        } catch (Throwable ignored) {
        }
        if (mc.screen != null || mc.level == null) {
            java.util.Arrays.fill(held, false);
            return;
        }
        if (!mc.isWindowActive()) return;
        if (refresh-- <= 0) {
            refresh = 40;
            refreshTaken(mc);
        }
        long win = GLFW.glfwGetCurrentContext();
        Config cf = Config.INSTANCE;
        MusicPlayer p = MusicPlayer.INSTANCE;
        for (int i = 0; i < codes.length; i++) {
            boolean down = !blocked[i] && GLFW.glfwGetKey(win, codes[i]) == GLFW.GLFW_PRESS;
            boolean edge = down && !held[i];
            held[i] = down;
            if (!edge) continue;
            switch (i) {
                case 0 -> {
                    if (p.isActive()) {
                        p.togglePause();
                    } else {
                        p.playLast();
                    }
                }
                case 1 -> p.next();
                case 2 -> p.previous();
                case 3 -> {
                    p.setShuffle(!p.isShuffle());
                    msg(mc, "Mix " + (p.isShuffle() ? "ligado" : "desligado"));
                }
                case 4 -> {
                    p.setRepeat(!p.isRepeat());
                    msg(mc, "Loop " + (p.isRepeat() ? "ligado" : "desligado"));
                }
                case 5 -> {
                    Path cp = p.getCurrentPath();
                    if (cp == null) msg(mc, "Nada tocando para favoritar");
                    else if (Playlists.INSTANCE.add("Favoritas", cp.getFileName().toString()))
                        msg(mc, "Adicionada às Favoritas");
                    else msg(mc, "Já está nas Favoritas");
                }
                case 6 -> p.playRandom();
                case 7, 9 -> {
                    p.setVolume(p.getVolume() + 0.05f);
                    msg(mc, "Volume " + Math.round(p.getVolume() * 100) + "%");
                }
                default -> {
                    p.setVolume(p.getVolume() - 0.05f);
                    msg(mc, "Volume " + Math.round(p.getVolume() * 100) + "%");
                }
            }
        }
    }
}
