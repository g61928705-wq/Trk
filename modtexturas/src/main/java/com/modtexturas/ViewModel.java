package com.modtexturas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.HumanoidArm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * "View model": posicao, tamanho, rotacao e estilo de balanco da mao/item em primeira pessoa.
 *
 * Baseado no recurso "Swing Hand" do SoupAPI (por Padej_, licenca MIT): as contas dos 5 estilos
 * (basico, entra, sai, desce, livre) e o valor padrao de cada opcao vem de la.
 */
public final class ViewModel {
    public static final String[] STYLES = {"Básico", "Entra", "Sai", "Desce", "Livre"};
    public static final String[] LABELS = {"Posição X", "Posição Y", "Posição Z", "Tamanho X", "Tamanho Y",
            "Tamanho Z", "Rotação X", "Rotação Y", "Rotação Z", "Giro do golpe X", "Giro do golpe Y",
            "Giro do golpe Z", "Velocidade (%)"};
    // limites e passo de cada valor (iguais na ordem de LABELS)
    private static final float[] MIN = {-10, -10, -10, 0.01f, 0.01f, 0.01f, -360, -360, -360, -360, -360, -360, 10};
    private static final float[] MAX = {10, 10, 10, 10, 10, 10, 360, 360, 360, 360, 360, 360, 500};
    private static final float[] STEP = {0.05f, 0.05f, 0.05f, 0.05f, 0.05f, 0.05f, 5, 5, 5, 5, 5, 5, 10};
    private static final float[] DEF = {0.5f, -0.3f, -0.7f, 0.5f, 0.5f, 0.5f, 0, 0, 0, -80, 90, 0, 100};

    public static final String[] PRESET_NAMES = {"Padrão", "Estilo Soup", "Baixa", "Grande", "Sem giro", "Rápida"};
    // posicao XYZ, tamanho XYZ, rotacao XYZ, giro do golpe XYZ, velocidade
    private static final float[][] PRESETS = {
            DEF,
            {0.3f, -0.3f, -1.0f, 2.0f, 0.26f, 2.0f, 0, 0, 0, -60, 0, 0, 100},
            {0.55f, -0.5f, -0.8f, 0.4f, 0.4f, 0.4f, 0, 0, 0, -60, 60, 0, 100},
            {0.4f, -0.3f, -0.9f, 0.75f, 0.75f, 0.75f, 0, 0, 0, -80, 90, 0, 100},
            {0.5f, -0.3f, -0.7f, 0.5f, 0.5f, 0.5f, 0, 0, 0, 0, 0, 0, 100},
            {0.5f, -0.3f, -0.7f, 0.5f, 0.5f, 0.5f, 0, 0, 0, -80, 90, 0, 220}};

    public void preset(int i) {
        System.arraycopy(PRESETS[i], 0, v, 0, v.length);
        style = i == 0 ? 0 : 4;
        save();
    }

    public boolean isPreset(int i) {
        if (i == 0 ? style != 0 : style != 4) return false;
        for (int k = 0; k < v.length; k++) if (Math.abs(v[k] - PRESETS[i][k]) > 0.0005f) return false;
        return true;
    }

    public static final ViewModel I = new ViewModel();

    public boolean on = false;
    public int style = 0;
    public final float[] v = DEF.clone();

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("modtexturas_viewmodel.json");
    }

    public void load() {
        try {
            String txt = Persist.read(file());
            if (txt == null) return;
            JsonObject o = gson.fromJson(txt, JsonObject.class);
            if (o == null) return;
            if (o.has("on")) on = o.get("on").getAsBoolean();
            if (o.has("style")) style = Math.max(0, Math.min(4, o.get("style").getAsInt()));
            for (int i = 0; i < v.length; i++) {
                if (o.has("v" + i)) v[i] = Math.max(MIN[i], Math.min(MAX[i], o.get("v" + i).getAsFloat()));
            }
        } catch (Exception ignored) {
        }
    }

    public void save() {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("on", on);
            o.addProperty("style", style);
            for (int i = 0; i < v.length; i++) o.addProperty("v" + i, v[i]);
            Persist.write(file(), gson.toJson(o));
        } catch (Exception ignored) {
        }
    }

    public void reset() {
        style = 0;
        System.arraycopy(DEF, 0, v, 0, v.length);
        save();
    }

    public void step(int i, int dir) {
        float n = v[i] + dir * STEP[i];
        n = Math.round(n * 1000f) / 1000f;
        v[i] = Math.max(MIN[i], Math.min(MAX[i], n));
        save();
    }

    public static float def(int i) {
        return DEF[i];
    }

    public boolean isDef(int i) {
        return Math.abs(v[i] - DEF[i]) < 0.0005f;
    }

    /** Poe um valor (dentro dos limites) e salva. */
    public void set(int i, float x) {
        v[i] = Math.max(MIN[i], Math.min(MAX[i], x));
        save();
    }

    public void resetOne(int i) {
        v[i] = DEF[i];
        save();
    }

    /** Texto pra caixa de digitar: sem zeros sobrando (0.3, -1, 0.26). */
    public String edit(int i) {
        String t = String.format(Locale.ROOT, "%.3f", v[i]);
        if (t.indexOf('.') >= 0) {
            t = t.replaceAll("0+$", "");
            if (t.endsWith(".")) t = t.substring(0, t.length() - 1);
        }
        return t;
    }

    public String show(int i) {
        if (i == 12) return String.valueOf(Math.round(v[i]));
        if (i >= 6) return String.valueOf(Math.round(v[i]));
        return String.format(Locale.ROOT, "%.2f", v[i]);
    }

    /** Chamado no lugar da animacao de golpe do jogo (veja mixin/HandMixin). */
    public void apply(PoseStack ps, HumanoidArm arm, float swing) {
        boolean right = arm == HumanoidArm.RIGHT;
        float side = right ? 1f : -1f;
        float armK = right ? -10f : 10f;
        float f6 = (float) Math.sin(Math.sqrt(Math.max(0f, swing * v[12] / 100f)) * Math.PI);
        f6 = Math.max(f6, 0.05f);
        switch (style) {
            case 0: { // basico
                ps.translate(side * 0.5f, -0.3f, -0.7f);
                ps.scale(0.55f, 0.55f, 0.55f);
                float a = -45f * f6;
                float b = armK * 3.0f * f6;
                ps.mulPose(Axis.XP.rotationDegrees(a));
                ps.mulPose(Axis.YP.rotationDegrees(b));
                ps.translate(0f, 0f, 0.1f * f6);
                break;
            }
            case 1: { // entra
                ps.translate(side * 1.5f, -0.8f, -2.7f);
                ps.scale(1.3f, 1.3f, 1.3f);
                float b = armK * 8.5f * f6;
                ps.mulPose(Axis.YP.rotationDegrees(-70f - b));
                ps.mulPose(Axis.ZP.rotationDegrees(65f + b * -0.25f));
                break;
            }
            case 2: { // sai
                ps.translate(side * 1.5f, -0.8f, -2.7f);
                ps.scale(1.3f, 1.3f, 1.3f);
                float b = armK * 8.5f * f6;
                ps.mulPose(Axis.YP.rotationDegrees(-70f + b));
                ps.mulPose(Axis.ZP.rotationDegrees(65f + b * -0.25f));
                break;
            }
            case 3: { // desce
                ps.translate(side * 1.5f, -0.8f, -2.7f);
                ps.scale(1.3f, 1.3f, 1.3f);
                float b = armK * 6.5f * f6;
                ps.mulPose(Axis.YP.rotationDegrees(-70f));
                ps.mulPose(Axis.ZP.rotationDegrees(65f + b * -0.35f));
                break;
            }
            default: { // livre: usa os valores configurados
                ps.translate(side * v[0], v[1], v[2]);
                ps.scale(v[3], v[4], v[5]);
                float sx = f6 * v[9];
                float sy = f6 * ((right ? -1f : 1f) * v[10]);
                float sz = f6 * v[11];
                ps.mulPose(Axis.XP.rotationDegrees(v[6] + sx));
                ps.mulPose(Axis.YP.rotationDegrees(v[7] + sy));
                ps.mulPose(Axis.ZP.rotationDegrees(v[8] + sz));
                break;
            }
        }
    }
}
