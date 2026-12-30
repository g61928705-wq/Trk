package com.modtexturas;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

/**
 * Emotes: o seu personagem faz uma danca/gesto (so aparece no SEU jogo, em 3a pessoa).
 * O corpo do Minecraft so gira cabeca, bracos e pernas, entao as aproximacoes sao simples.
 */
public final class Emotes {
    public static final Emotes I = new Emotes();

    public static final String[] NAMES = {
            "Frio (Free Fire)", "Dança do Jamal", "Floss (Fortnite)", "Orange Justice", "Dança padrão (Fortnite)",
            "Take the L (Fortnite)", "Dab", "Roblox: Dança 1", "Roblox: Comemorar", "Roblox: Rir",
            "Roblox: Apontar", "Roblox: Dança 3", "Macarena", "Moonwalk", "Gangnam Style",
            "Robô", "Polichinelo", "Zumbi", "Corrida Naruto", "T-pose",
            "Reverência", "Giro", "Rebolar", "Quadradinho (funk)", "Passinho (funk)",
            "Aplauso", "Salto de comemoração", "Boxe", "Karatê", "Guitarra imaginária",
            "Cantor", "Acenar", "Pensando", "Facepalm", "Continência",
            "Pose de herói", "Voando (super-herói)", "Ioga (árvore)", "Agachamento", "Corrida parada",
            "Shuffle", "Charleston", "Twist", "Dança do pato", "Onda",
            "Nadar", "Bateria", "Torcida", "Pose ninja", "Vitória"
    };

    /** Todas as emotes: as 50 primeiras + as 50 dancas com musica. */
    public static final String[] ALL = new String[NAMES.length + Dances.COUNT];
    /** So o Passinho do Jamal aparece no menu (os outros ficam guardados, mas escondidos). */
    public static final int[] SHOWN = {NAMES.length + Dances.indexOf("Passinho do Jamal"), NAMES.length + Dances.indexOf(Dances.DEVIL)};

    static {
        System.arraycopy(NAMES, 0, ALL, 0, NAMES.length);
        for (int i = 0; i < Dances.COUNT; i++) ALL[NAMES.length + i] = "\u266B " + Dances.name(i);
    }

    private net.minecraft.client.resources.sounds.SoundInstance music;

    private long segAt;

    private static long now0() {
        return System.currentTimeMillis();
    }

    private boolean ext;
    private long extBase;
    private float extPos;

    private boolean useExt() {
        return Util.I.b("danSrc") == 1 && ExtMusic.available();
    }

    private void startMusic(Minecraft mc) {
        stopMusic(mc);
        int d = cur - NAMES.length;
        ext = false;
        spec = null;
        if (d >= 0 && Dances.special(d) != null) {
            java.nio.file.Path f = ExtMusic.available() ? ExtMusic.findFile("jamal") : null;
            if (f != null && ExtMusic.playFile(f)) {
                ext = true;
                spec = Dances.special(d);
                extPos = -1;
                return;
            }
            if (mc.player != null) mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("Coloque o arquivo passinho-do-jamal.ogg na pasta de músicas do Mod Música (precisa do Mod Música).").withStyle(net.minecraft.ChatFormatting.YELLOW), true);
        }
        if (d >= 0 && Util.I.b("danSrc") == 1) {
            if (ExtMusic.available()) {
                ext = true;
                ExtMusic.ensurePlaying();
                extPos = -1;
                float[] sg = Dances.segment(d);
                if (sg != null) ExtMusic.seek(sg[0]);
                return;
            }
            if (mc.player != null) mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("Mod Música não encontrado: usando a música do mod.").withStyle(net.minecraft.ChatFormatting.YELLOW), true);
        }
        if (d >= 0 && Dances.silent(d)) return;
        if (d < 0 || Util.I.b("danMusic") != 1) return;
        float vol = new float[]{.25f, .5f, .75f, 1f}[Math.min(3, Util.I.b("danVol"))];
        music = net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(Compat.danceSound(Dances.STYLE[Dances.style(d)]), 1f, vol);
        mc.getSoundManager().play(music);
    }

    private float[] spec;

    private void stopMusic(Minecraft mc) {
        if (spec != null) {
            ExtMusic.stopSpecial();
            spec = null;
        }
        if (music != null) mc.getSoundManager().stop(music);
        music = null;
    }

    private static final float[] POSE = new float[16];
    private int cur = -1;
    private long start;
    private CameraType oldCam;

    public int current() {
        return cur;
    }

    /** true quando o rostinho de diabo deve aparecer na cabeca do jogador local. */
    public boolean devilFace() {
        if (cur < NAMES.length || cur < 0) return false;
        if (!Dances.DEVIL.equals(Dances.name(cur - NAMES.length))) return false;
        return Dances.devilFace((System.nanoTime() - start) / 1e9f);
    }

    public boolean active() {
        return cur >= 0;
    }

    public void play(int id) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (cur < 0) oldCam = mc.options.getCameraType();
        cur = id;
        start = System.nanoTime();
        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        startMusic(mc);
    }

    public void stop() {
        if (cur < 0) return;
        cur = -1;
        Minecraft mc = Minecraft.getInstance();
        stopMusic(mc);
        if (oldCam != null) mc.options.setCameraType(oldCam);
    }

    public void tick(Minecraft mc) {
        if (cur < 0) return;
        if (mc.player == null || mc.level == null || !mc.player.isAlive()) {
            cur = -1;
            stopMusic(mc);
            return;
        }
        if (music != null && !mc.getSoundManager().isActive(music)) startMusic(mc);
        if (ext) {
            float pp = ExtMusic.position();
            float[] sg = Dances.segment(cur - NAMES.length);
            if (sg != null && (pp >= sg[1] || pp < sg[0] - 1.5f) && now0() - segAt > 800) {
                segAt = now0();
                ExtMusic.seek(sg[0]);
                extPos = -1;
            }
            long now = System.nanoTime();
            if (extPos < 0 || Math.abs(extPos + (now - extBase) / 1e9f - pp) > .12f) {
                extPos = pp;
                extBase = now;
            }
        }
        var o = mc.options;
        boolean moved = o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown()
                || o.keyJump.isDown() || o.keyShift.isDown() || o.keyAttack.isDown() || o.keyUse.isDown();
        if (moved && mc.screen == null) stop();
    }

    /** Eh o jogador local (comparando a posicao, que muda de nome entre versoes). */
    public boolean isMe(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        double dx = x - mc.player.getX(), dy = y - mc.player.getY(), dz = z - mc.player.getZ();
        return dx * dx + dy * dy + dz * dz < 0.36;
    }

    public boolean isMe(Object e) {
        return e == Minecraft.getInstance().player;
    }

    private static void set(ModelPart p, float x, float y, float z, float k) {
        p.xRot += (x - p.xRot) * k;
        p.yRot += (y - p.yRot) * k;
        p.zRot += (z - p.zRot) * k;
    }

    @SuppressWarnings({"rawtypes"})
    public void apply(Object model) {
        if (cur < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.getCameraType().isFirstPerson()) return;
        if (!(model instanceof HumanoidModel)) return;
        HumanoidModel hm = (HumanoidModel) model;
        float s = (System.nanoTime() - start) / 1e9f;
        float k = Math.min(1f, s * 5f);
        float[] p = POSE;
        java.util.Arrays.fill(p, 0f);
        pose(cur, s, p);
        set(hm.head, p[0], p[1], p[2], k);
        set(hm.body, p[4], p[3], 0f, k);
        set(hm.rightArm, p[5], p[6], p[7], k);
        set(hm.leftArm, p[8], p[9], p[10], k);
        set(hm.rightLeg, p[11], 0f, p[12], k);
        set(hm.leftLeg, p[13], 0f, p[14], k);
        float dy = p[15] * 16f * k;
        hm.head.y -= dy;
        hm.body.y -= dy;
        hm.rightArm.y -= dy;
        hm.leftArm.y -= dy;
        hm.rightLeg.y -= dy;
        hm.leftLeg.y -= dy;
        Compat.overlay(hm);
    }

    private float[] manualBpm = {0, 70, 80, 90, 100, 110, 120, 130, 140, 150, 160, 170, 180};

    private void dancePose(int d, float s, float[] p) {
        if (!ext) {
            Dances.pose(d, s, p);
            return;
        }
        float t = extPos + (System.nanoTime() - extBase) / 1e9f;
        int mb = Math.min(Util.I.b("danBpm"), manualBpm.length - 1);
        float bpm = 0f, off = 0f;
        if (spec != null) {
            if (extPos < 0) {
                Dances.pose(d, s, p);
                return;
            }
            Dances.pose(d, t, p, spec[0], spec[1]);
            return;
        }
        if (mb > 0) bpm = manualBpm[mb];
        float[] r = BeatAnalyzer.get(ExtMusic.path());
        if (r != null && !Float.isNaN(r[0])) {
            if (mb == 0) bpm = r[0];
            off = r[1];
        }
        if (extPos < 0 || bpm <= 0) {
            Dances.pose(d, s, p);
            return;
        }
        Dances.pose(d, t, p, bpm, off);
    }

    private static float sn(double v) {
        return (float) Math.sin(v);
    }

    /**
     * p: 0 cabeca X, 1 cabeca Y, 2 cabeca Z, 3 corpo Y, 4 corpo X, 5-7 braco D xyz, 8-10 braco E xyz,
     * 11 perna D X, 12 perna D Z, 13 perna E X, 14 perna E Z, 15 pulo (blocos).
     */
    private static void pose(int id, float s, float[] p) {
        if (id >= NAMES.length) {
            I.dancePose(id - NAMES.length, s, p);
            return;
        }
        float a, b, c;
        switch (id) {
            case 0 -> { // Frio
                a = sn(s * 45) * .05f;
                p[0] = .35f + a;
                p[2] = a;
                p[4] = .2f;
                p[5] = -1.0f;
                p[6] = -.8f + a;
                p[8] = -1.0f;
                p[9] = .8f - a;
                p[12] = .06f;
                p[14] = -.06f;
                p[15] = Math.abs(sn(s * 45)) * .012f;
            }
            case 1 -> { // Jamal (aproximada)
                a = sn(s * 8);
                p[15] = Math.abs(a) * .12f;
                p[5] = -1.2f + a * .7f;
                p[8] = -1.2f - a * .7f;
                p[6] = -.3f;
                p[9] = .3f;
                p[3] = sn(s * 4) * .4f;
                p[2] = sn(s * 4) * .15f;
                p[11] = a * .5f;
                p[13] = -a * .5f;
            }
            case 2 -> { // Floss
                a = sn(s * 10);
                p[5] = .3f;
                p[8] = .3f;
                p[7] = a * .9f;
                p[10] = a * .9f;
                p[3] = -a * .5f;
                p[12] = -a * .2f;
                p[14] = -a * .2f;
                p[15] = Math.abs(a) * .04f;
            }
            case 3 -> { // Orange Justice
                a = sn(s * 12);
                b = sn(s * 6);
                p[5] = -.8f + a * .8f;
                p[8] = -.8f - a * .8f;
                p[6] = -.4f;
                p[9] = .4f;
                p[12] = b * .5f;
                p[14] = b * .5f;
                p[3] = b * .5f;
                p[15] = Math.abs(b) * .08f;
            }
            case 4 -> { // Dança padrão
                a = sn(s * 6);
                p[5] = -1.6f - a * 1.0f;
                p[8] = -1.6f + a * 1.0f;
                p[7] = .3f;
                p[10] = -.3f;
                p[3] = a * .4f;
                p[12] = a * .3f;
                p[14] = a * .3f;
                p[15] = Math.abs(sn(s * 12)) * .04f;
            }
            case 5 -> { // Take the L
                a = sn(s * 5);
                p[5] = -2.8f;
                p[7] = .2f;
                p[8] = -.6f;
                p[10] = -.5f;
                p[2] = a * .1f;
                p[3] = a * .3f;
                p[12] = .15f;
                p[14] = -.15f;
                p[15] = Math.abs(a) * .06f;
            }
            case 6 -> { // Dab
                a = 1f + sn(s * 6) * .05f;
                p[0] = .7f * a;
                p[1] = .6f;
                p[5] = -2.6f;
                p[7] = .4f;
                p[8] = -1.7f;
                p[9] = .9f;
                p[4] = .1f;
            }
            case 7 -> { // Roblox: Dança 1
                a = sn(s * 8);
                p[5] = -2.9f + a * .3f;
                p[7] = .4f + a * .2f;
                p[8] = -2.9f - a * .3f;
                p[10] = -.4f - a * .2f;
                p[12] = .12f;
                p[14] = -.12f;
                p[15] = Math.abs(sn(s * 4)) * .1f;
            }
            case 8 -> { // Roblox: Comemorar
                a = sn(s * 6);
                p[15] = Math.abs(a) * .5f;
                p[5] = -3.0f;
                p[8] = -3.0f;
                p[7] = .3f + a * .3f;
                p[10] = -.3f - a * .3f;
                p[12] = .3f;
                p[14] = -.3f;
            }
            case 9 -> { // Roblox: Rir
                a = sn(s * 18);
                p[4] = -.3f + a * .12f;
                p[0] = -.4f;
                p[5] = -.9f;
                p[6] = -.8f;
                p[8] = -.9f;
                p[9] = .8f;
                p[15] = Math.abs(a) * .03f;
            }
            case 10 -> { // Roblox: Apontar
                a = sn(s * 6);
                p[5] = -1.57f + a * .08f;
                p[3] = -.3f;
                p[1] = .3f;
                p[8] = .1f;
            }
            case 11 -> { // Roblox: Dança 3
                a = sn(s * 7);
                p[5] = -1.3f + a;
                p[8] = -1.3f - a;
                p[7] = .5f;
                p[10] = -.5f;
                p[11] = a * .8f;
                p[13] = -a * .8f;
                p[3] = a * .6f;
                p[1] = -a * .4f;
                p[15] = Math.abs(a) * .08f;
            }
            case 12 -> { // Macarena
                int seg = (int) (s / .7f) % 6;
                switch (seg) {
                    case 0 -> p[5] = -1.57f;
                    case 1 -> {
                        p[5] = -1.57f;
                        p[8] = -1.57f;
                    }
                    case 2 -> {
                        p[5] = -1.3f;
                        p[6] = -1.2f;
                        p[8] = -.2f;
                    }
                    case 3 -> {
                        p[5] = -2.6f;
                        p[6] = -.6f;
                        p[8] = -2.6f;
                        p[9] = .6f;
                    }
                    case 4 -> {
                        p[5] = -.6f;
                        p[7] = .7f;
                        p[8] = -.6f;
                        p[10] = -.7f;
                    }
                    default -> {
                        p[5] = -.6f;
                        p[7] = .7f;
                        p[8] = -.6f;
                        p[10] = -.7f;
                        p[3] = sn(s * 10) * .5f;
                    }
                }
                p[3] += sn(s * 3) * .1f;
            }
            case 13 -> { // Moonwalk
                a = sn(s * 5);
                p[11] = a * .5f;
                p[13] = -a * .5f;
                p[5] = -.6f - a * .2f;
                p[8] = .3f;
                p[7] = .5f;
                p[4] = -.05f;
                p[15] = Math.abs(a) * .02f;
            }
            case 14 -> { // Gangnam Style
                a = sn(s * 10);
                p[15] = Math.abs(a) * .15f;
                p[5] = -1.3f;
                p[8] = -1.3f;
                p[6] = -.5f + a * .4f;
                p[9] = .5f + a * .4f;
                p[11] = -Math.max(0, a) * 1.0f;
                p[13] = -Math.max(0, -a) * 1.0f;
            }
            case 15 -> { // Robô
                int seg = (int) (s * 3) % 4;
                p[5] = seg % 2 == 0 ? -1.57f : 0f;
                p[8] = seg % 2 == 1 ? -1.57f : 0f;
                p[1] = seg % 2 == 0 ? .6f : -.6f;
                p[3] = seg < 2 ? .4f : -.4f;
                p[7] = .1f;
                p[10] = -.1f;
            }
            case 16 -> { // Polichinelo
                a = (sn(s * 8) + 1f) / 2f;
                p[7] = a * 2.9f;
                p[10] = -a * 2.9f;
                p[12] = a * .5f;
                p[14] = -a * .5f;
                p[15] = a * .2f;
            }
            case 17 -> { // Zumbi
                a = sn(s * 3);
                p[5] = -1.57f + a * .1f;
                p[8] = -1.57f - a * .1f;
                p[0] = .3f;
                p[2] = sn(s * 2) * .2f;
                p[4] = .25f;
                p[11] = a * .3f;
                p[13] = -a * .3f;
            }
            case 18 -> { // Corrida Naruto
                a = sn(s * 14);
                p[5] = 1.3f;
                p[8] = 1.3f;
                p[4] = .7f;
                p[0] = -.5f;
                p[11] = a * 1.2f;
                p[13] = -a * 1.2f;
                p[15] = Math.abs(a) * .04f;
            }
            case 19 -> { // T-pose
                p[7] = 1.57f;
                p[10] = -1.57f;
            }
            case 20 -> { // Reverência
                a = (1f - (float) Math.cos(s * 2)) / 2f;
                p[4] = a * 1.2f;
                p[0] = a * .3f;
                p[5] = -a * .6f;
                p[6] = -a * .5f;
                p[8] = a * .5f;
            }
            case 21 -> { // Giro
                a = s * 9f;
                p[1] = a;
                p[3] = a;
                p[7] = 1.2f;
                p[10] = -1.2f;
                p[15] = Math.abs(sn(s * 4)) * .05f;
            }
            case 22 -> { // Rebolar
                a = sn(s * 9);
                p[3] = a * .5f;
                p[5] = -2.2f;
                p[8] = -2.2f;
                p[7] = .3f;
                p[10] = -.3f;
                p[12] = a * .2f;
                p[14] = a * .2f;
                p[15] = Math.abs(a) * .05f;
            }
            case 23 -> { // Quadradinho
                a = sn(s * 5);
                p[12] = Math.max(0, a) * .6f;
                p[14] = Math.min(0, a) * .6f;
                p[5] = -.8f + a * .4f;
                p[8] = -.8f - a * .4f;
                p[3] = a * .3f;
                p[15] = Math.abs(a) * .05f;
            }
            case 25 -> { // Aplauso
                a = Math.abs(sn(s * 12));
                p[5] = -1.3f;
                p[8] = -1.3f;
                p[6] = -.5f + a * .5f;
                p[9] = .5f - a * .5f;
                p[0] = .1f;
            }
            case 26 -> { // Salto de comemoracao
                a = Math.abs(sn(s * 5));
                p[15] = a * .45f;
                p[5] = -3.0f;
                p[8] = -3.0f;
                p[7] = .3f;
                p[10] = -.3f;
                p[11] = -a * .4f;
                p[13] = a * .4f;
            }
            case 27 -> { // Boxe
                a = sn(s * 9);
                b = sn(s * 9 + 3.14f);
                p[5] = -1.4f - Math.max(0, a) * .8f;
                p[8] = -1.4f - Math.max(0, b) * .8f;
                p[6] = -.4f;
                p[9] = .4f;
                p[3] = a * .25f;
                p[4] = .15f;
                p[12] = .2f;
                p[14] = -.2f;
                p[15] = Math.abs(a) * .02f;
            }
            case 28 -> { // Karate
                a = Math.max(0, sn(s * 4));
                p[5] = -1.5f;
                p[8] = -1.0f - a * .6f;
                p[6] = -.3f;
                p[11] = -a * 1.3f;
                p[12] = .25f;
                p[14] = -.25f;
                p[3] = .3f;
                p[15] = a * .03f;
            }
            case 29 -> { // Guitarra imaginaria
                a = sn(s * 10);
                p[5] = -1.0f + a * .2f;
                p[6] = -.7f;
                p[8] = -1.1f;
                p[9] = .5f;
                p[0] = sn(s * 5) * .25f;
                p[3] = .3f;
                p[12] = .2f;
                p[14] = -.2f;
                p[15] = Math.abs(sn(s * 5)) * .03f;
            }
            case 30 -> { // Cantor (microfone)
                a = sn(s * 3);
                p[5] = -1.9f;
                p[6] = -.9f;
                p[8] = -.2f + a * .3f;
                p[10] = -.3f;
                p[0] = -.2f + a * .1f;
                p[4] = -.1f;
                p[15] = Math.abs(a) * .02f;
            }
            case 31 -> { // Acenar
                a = sn(s * 8);
                p[5] = -2.9f;
                p[7] = .3f + a * .5f;
            }
            case 32 -> { // Pensando
                p[5] = -2.2f;
                p[6] = -1.0f;
                p[8] = -1.0f;
                p[9] = .8f;
                p[0] = .3f;
                p[1] = sn(s * 1.5f) * .3f;
            }
            case 33 -> { // Facepalm
                a = Math.min(1f, s * 2f);
                p[5] = -2.7f * a;
                p[6] = -.4f * a;
                p[0] = .5f * a;
                p[4] = .1f * a;
                p[8] = 0;
            }
            case 34 -> { // Continencia
                p[5] = -2.6f;
                p[6] = -1.0f;
                p[7] = .3f;
                p[0] = -.1f;
            }
            case 35 -> { // Pose de heroi
                p[5] = -.2f;
                p[7] = .9f;
                p[6] = .6f;
                p[8] = -.2f;
                p[10] = -.9f;
                p[9] = -.6f;
                p[12] = .2f;
                p[14] = -.2f;
                p[0] = -.15f;
            }
            case 36 -> { // Voando (super-heroi)
                p[5] = -3.1f;
                p[8] = -.1f;
                p[10] = -.1f;
                p[4] = .9f;
                p[0] = -.7f;
                p[11] = .5f;
                p[13] = .3f;
                p[15] = .35f + sn(s * 3) * .05f;
            }
            case 37 -> { // Ioga arvore
                p[5] = -3.1f;
                p[8] = -3.1f;
                p[7] = .2f;
                p[10] = -.2f;
                p[13] = -1.4f;
                p[14] = -.7f;
                p[3] = 0;
                p[0] = sn(s * 1.2f) * .03f;
            }
            case 38 -> { // Agachamento
                a = (1f - (float) Math.cos(s * 3.5f)) / 2f;
                p[5] = -1.5f;
                p[8] = -1.5f;
                p[11] = -a * 1.3f;
                p[13] = -a * 1.3f;
                p[4] = a * .5f;
                p[15] = -a * .35f;
            }
            case 39 -> { // Corrida parada
                a = sn(s * 14);
                p[11] = a * 1.2f;
                p[13] = -a * 1.2f;
                p[5] = -a * 1.1f;
                p[8] = a * 1.1f;
                p[4] = .2f;
                p[15] = Math.abs(a) * .06f;
            }
            case 40 -> { // Shuffle
                a = sn(s * 12);
                p[12] = Math.max(0, a) * .35f;
                p[14] = Math.min(0, a) * .35f;
                p[11] = a * .35f;
                p[13] = -a * .35f;
                p[5] = -.6f + a * .4f;
                p[8] = -.6f - a * .4f;
                p[4] = .2f;
                p[15] = Math.abs(a) * .04f;
            }
            case 41 -> { // Charleston
                a = sn(s * 10);
                p[11] = Math.max(0, a) * 1.1f;
                p[13] = Math.max(0, -a) * 1.1f;
                p[5] = -a * .9f;
                p[8] = a * .9f;
                p[7] = .5f;
                p[10] = -.5f;
                p[15] = Math.abs(a) * .03f;
            }
            case 42 -> { // Twist
                a = sn(s * 8);
                p[3] = a * .7f;
                p[1] = -a * .5f;
                p[5] = -1.0f;
                p[8] = -1.0f;
                p[6] = a * .5f;
                p[9] = a * .5f;
                p[12] = .15f;
                p[14] = -.15f;
                p[15] = Math.abs(sn(s * 4)) * .03f;
            }
            case 43 -> { // Danca do pato
                a = Math.abs(sn(s * 7));
                p[5] = -1.5f;
                p[8] = -1.5f;
                p[6] = -.7f + a * .7f;
                p[9] = .7f - a * .7f;
                p[4] = .3f;
                p[0] = -.2f;
                p[11] = -a * .4f;
                p[13] = -a * .4f;
                p[15] = -a * .06f;
            }
            case 44 -> { // Onda
                a = sn(s * 6);
                p[5] = -1.5f + a * .9f;
                p[8] = -1.5f - a * .9f;
                p[7] = .5f + a * .3f;
                p[10] = -.5f + a * .3f;
                p[3] = a * .25f;
                p[4] = .1f;
            }
            case 45 -> { // Nadar
                a = s * 7f;
                p[5] = -sn(a) * 2.4f - 1.5f;
                p[8] = -sn(a + 3.14f) * 2.4f - 1.5f;
                p[4] = 1.0f;
                p[0] = -.8f;
                p[11] = sn(s * 14) * .4f;
                p[13] = -sn(s * 14) * .4f;
                p[15] = .3f;
            }
            case 46 -> { // Bateria
                a = sn(s * 16);
                b = sn(s * 16 + 2f);
                p[5] = -1.3f - Math.max(0, a) * .8f;
                p[8] = -1.3f - Math.max(0, b) * .8f;
                p[6] = -.3f;
                p[9] = .3f;
                p[12] = .3f;
                p[14] = -.3f;
                p[11] = -.8f - Math.max(0, sn(s * 8)) * .3f;
                p[0] = sn(s * 4) * .15f;
                p[15] = Math.abs(sn(s * 8)) * .02f;
            }
            case 47 -> { // Torcida (pompons)
                a = sn(s * 7);
                p[5] = -3.0f + a * .3f;
                p[8] = -3.0f - a * .3f;
                p[7] = .3f + Math.abs(a) * .3f;
                p[10] = -.3f - Math.abs(a) * .3f;
                p[12] = .2f;
                p[14] = -.2f;
                p[15] = Math.abs(sn(s * 7)) * .1f;
            }
            case 48 -> { // Pose ninja
                p[5] = -1.7f;
                p[6] = -.9f;
                p[8] = -1.7f;
                p[9] = .9f;
                p[3] = .5f;
                p[4] = .1f;
                p[11] = -.2f;
                p[12] = .4f;
                p[14] = -.1f;
                p[13] = .3f;
                p[15] = -.05f;
            }
            case 49 -> { // Vitoria
                a = Math.min(1f, s * 3f);
                p[5] = -3.0f * a;
                p[8] = -3.0f * a;
                p[7] = .4f * a + sn(s * 6) * .1f;
                p[10] = -.4f * a - sn(s * 6) * .1f;
                p[0] = -.35f * a;
                p[4] = -.15f * a;
                p[15] = Math.abs(sn(s * 4)) * .04f;
            }
            default -> { // Passinho
                a = sn(s * 14);
                b = sn(s * 7);
                p[11] = a * .5f;
                p[13] = -a * .5f;
                p[5] = -.7f + b * .5f;
                p[8] = -.7f - b * .5f;
                p[4] = .15f;
                p[3] = b * .3f;
                p[15] = Math.abs(a) * .05f;
            }
        }
    }
}
