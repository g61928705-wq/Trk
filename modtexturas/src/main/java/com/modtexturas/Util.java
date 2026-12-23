package com.modtexturas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** As 50 utilidades (HUD, visao, jogabilidade e avisos). Tudo so do lado do cliente. */
public final class Util {
    public static final Util I = new Util();

    public static final class F {
        public final String id, nome, desc;
        public final int g;

        F(String id, int g, String nome, String desc) {
            this.id = id;
            this.g = g;
            this.nome = nome;
            this.desc = desc;
        }
    }

    public static final String[] GRUPOS = {"HUD", "Visão", "Jogo", "Avisos"};

    public static final F[] FEATS = {
            // ---- HUD
            new F("fps", 0, "FPS", "Mostra os quadros por segundo."),
            new F("coords", 0, "Coordenadas", "Mostra X, Y e Z onde você está."),
            new F("dir", 0, "Direção", "Para onde você olha: N, S, L, O e diagonais."),
            new F("hora", 0, "Hora do jogo", "Relógio do mundo (dia e noite)."),
            new F("relogio", 0, "Hora real", "A hora do seu aparelho."),
            new F("ping", 0, "Ping", "Latência com o servidor."),
            new F("cps", 0, "CPS", "Cliques por segundo (esquerdo e direito)."),
            new F("armadura", 0, "Armadura", "Cada peça com a durabilidade."),
            new F("mao", 0, "Item na mão", "Durabilidade e quantos você tem no total."),
            new F("totens", 0, "Contador de totens", "Quantos totens da imortalidade você tem."),
            new F("perolas", 0, "Contador de pérolas", "Pérolas do Ender no inventário."),
            new F("macas", 0, "Contador de maçãs", "Maçãs douradas no inventário."),
            new F("flechas", 0, "Contador de flechas", "Flechas no inventário."),
            new F("efeitos", 0, "Efeitos de poção", "Lista dos efeitos com o tempo que falta."),
            new F("vel", 0, "Velocidade", "Blocos por segundo."),
            new F("vidafome", 0, "Vida e fome", "Mostra os números exatos."),
            new F("xp", 0, "Nível de XP", "Seu nível de experiência."),
            new F("mem", 0, "Memória", "RAM usada pelo jogo."),
            new F("servidor", 0, "Servidor", "O endereço do servidor em que você está."),
            new F("sessao", 0, "Tempo de jogo", "Há quanto tempo você está jogando."),
            new F("dia", 0, "Dia do mundo", "Quantos dias se passaram no mundo."),
            new F("luz", 0, "Nível de luz", "A luz do bloco onde você está (monstros nascem com pouca luz)."),
            new F("mirabloco", 0, "Bloco mirado", "O nome do bloco que você está olhando."),
            new F("miramob", 0, "Mob mirado", "Nome e vida de quem você está olhando."),
            new F("recarga", 0, "Recarga do ataque", "A força do seu próximo golpe."),
            new F("marcas", 0, "Locais marcados", "Tecla J marca o lugar; mostra a distância e a direção."),
            new F("morte", 0, "Local da morte", "Mostra e avisa no chat onde você morreu."),
            // ---- Visao
            new F("noturna", 1, "Visão noturna", "Enxerga no escuro (só visual, só no seu jogo)."),
            new F("zoom", 1, "Zoom", "Segure a tecla C para aproximar. Toque em - e + para o zoom."),
            new F("fov", 1, "FOV personalizado", "Campo de visão de 30 a 110. Toque em - e +."),
            new F("semBobbing", 1, "Sem balanço da câmera", "Desliga a câmera balançando ao andar."),
            new F("esconderUI", 1, "Esconder interface", "Tecla F9 esconde ou mostra tudo da tela."),
            new F("particulas", 1, "Partículas mínimas", "Menos partículas, mais FPS."),
            new F("fpsLivre", 1, "FPS sem limite", "Tira o limite de FPS."),
            new F("vsync", 1, "Sem VSync", "Desliga a sincronização vertical."),
            // ---- Jogo
            new F("sprint", 2, "Correr automático", "Corre sozinho quando você anda pra frente."),
            new F("agachar", 2, "Agachar travado", "Tecla F6 agacha e fica agachado."),
            new F("andar", 2, "Andar sozinho", "Tecla F7 anda pra frente sem segurar."),
            new F("atacar", 2, "Segurar ataque", "Tecla F8 segura o botão de atacar."),
            new F("usar", 2, "Segurar usar", "Tecla F10 segura o botão de usar (pescar, comer)."),
            new F("pulo", 2, "Pulo automático", "Sobe blocos sozinho."),
            new F("copiar", 2, "Copiar coordenadas", "Tecla K copia X Y Z para colar no chat."),
            new F("limpar", 2, "Limpar chat", "Tecla End apaga o chat."),
            // ---- Avisos
            new F("durab", 3, "Durabilidade baixa", "Avisa quando ferramenta ou armadura está no fim."),
            new F("vida", 3, "Vida baixa", "Avisa quando sua vida está baixa."),
            new F("fome", 3, "Fome baixa", "Avisa quando você precisa comer."),
            new F("invcheio", 3, "Inventário cheio", "Avisa quando não cabe mais nada."),
            new F("totem", 3, "Sem totem na mão", "Avisa quando a mão secundária não tem totem."),
            new F("noite", 3, "Anoiteceu", "Avisa quando é hora de dormir."),
            new F("pausa", 3, "Lembrete de pausa", "Lembra de descansar. Toque em - e + para os minutos."),
    };

    // ---------------------------------------------------------------- Box PvP (alvo, anel, inventario, clima e hora)

    public static final class Opt {
        public final String id, label;
        public final String[] ch; // null = liga/desliga
        public final int def;

        Opt(String id, String label, String[] ch, int def) {
            this.id = id;
            this.label = label;
            this.ch = ch;
            this.def = def;
        }
    }

    public static final String[] BOX_TABS = {"Alvo", "Anel", "Inventário", "Clima e hora"};
    public static final Opt[][] BOX = {
            {new Opt("alvo", "HUD do alvo", null, 0),
                    new Opt("alvoPos", "Posição", new String[]{"Acima da mira", "Abaixo da mira", "Topo da tela"}, 0),
                    new Opt("alvoDist", "Mostrar distância", null, 1),
                    new Opt("alvoVida", "Mostrar vida em número", null, 1),
                    new Opt("alvoArm", "Mostrar armadura do alvo", null, 1)},
            {new Opt("anel", "Anel no alvo", null, 0),
                    new Opt("anelEst", "Estilo", new String[]{"Anel", "Anel duplo", "Espiral"}, 0),
                    new Opt("anelCor", "Cor", new String[]{"Branco", "Fogo", "Azul", "Verde", "Elétrico", "Coração", "Rosa"}, 0),
                    new Opt("anelHit", "Efeito ao acertar", null, 0)},
            {new Opt("inv", "Inventário na tela", null, 0),
                    new Opt("invPos", "Posição", new String[]{"Esquerda", "Direita", "Baixo esquerda"}, 0),
                    new Opt("invHot", "Mostrar a hotbar junto", null, 0)},
            {new Opt("clima", "Clima limpo (só no seu jogo)", null, 0),
                    new Opt("hora", "Hora fixa (só no seu jogo)", null, 0),
                    new Opt("horaVal", "Hora", new String[]{"Amanhecer", "Meio-dia", "Pôr do sol", "Noite", "Madrugada"}, 1)}
    };
    private static final int[] HORAS = {0, 6000, 12000, 18000, 22500};

    public final Map<String, Integer> box = new LinkedHashMap<>();

    private static Opt optOf(String id) {
        for (Opt[] t : BOX) for (Opt o : t) if (o.id.equals(id)) return o;
        return null;
    }

    public int b(String id) {
        Integer v = box.get(id);
        if (v != null) return v;
        Opt o = optOf(id);
        return o == null ? 0 : o.def;
    }

    public boolean bo(String id) {
        return b(id) != 0;
    }

    public void bstep(Opt o, int d) {
        if (o.ch == null) box.put(o.id, bo(o.id) ? 0 : 1);
        else box.put(o.id, Math.floorMod(b(o.id) + d, o.ch.length));
        save();
    }

    public final Map<String, Boolean> on = new LinkedHashMap<>();
    public int fov = 90, zoomFov = 30, pausaMin = 45;

    public static final class Mark {
        public String nome;
        public int x, y, z;
        public String dim;
    }

    public final List<Mark> marks = new ArrayList<>();

    public static KeyMapping K_ZOOM, K_HIDE, K_SNEAK, K_WALK, K_ATK, K_USE, K_MARK, K_COPY, K_CHAT;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    // ---------------------------------------------------------------- config

    private Path cfgFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("modtexturas_util.json");
    }

    public boolean is(String id) {
        return Boolean.TRUE.equals(on.get(id));
    }

    public void toggle(String id) {
        on.put(id, !is(id));
        save();
    }

    public void allOff() {
        on.clear();
        save();
    }

    public int count() {
        int n = 0;
        for (F f : FEATS) if (is(f.id)) n++;
        return n;
    }

    public void step(String id, int d) {
        if (id.equals("fov")) fov = Mth.clamp(fov + d * 5, 30, 110);
        else if (id.equals("zoom")) zoomFov = Mth.clamp(zoomFov + d * 5, 30, 70);
        else if (id.equals("pausa")) pausaMin = Mth.clamp(pausaMin + d * 5, 5, 180);
        save();
    }

    /** Texto do valor ajustavel de uma funcao (ou null se nao tem). */
    public String value(String id) {
        if (id.equals("fov")) return String.valueOf(fov);
        if (id.equals("zoom")) return String.valueOf(zoomFov);
        if (id.equals("pausa")) return pausaMin + " min";
        return null;
    }

    public void load() {
        try {
            Path f = cfgFile();
            if (!Files.exists(f)) return;
            JsonObject o = gson.fromJson(Files.readString(f, StandardCharsets.UTF_8), JsonObject.class);
            if (o == null) return;
            if (o.has("on")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("on").entrySet()) {
                    on.put(e.getKey(), e.getValue().getAsBoolean());
                }
            }
            if (o.has("box")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("box").entrySet()) box.put(e.getKey(), e.getValue().getAsInt());
            }
            if (o.has("fov")) fov = Mth.clamp(o.get("fov").getAsInt(), 30, 110);
            if (o.has("zoomFov")) zoomFov = Mth.clamp(o.get("zoomFov").getAsInt(), 30, 70);
            if (o.has("pausaMin")) pausaMin = Mth.clamp(o.get("pausaMin").getAsInt(), 5, 180);
            if (o.has("marks")) {
                for (JsonElement e : o.getAsJsonArray("marks")) {
                    JsonObject m = e.getAsJsonObject();
                    Mark k = new Mark();
                    k.nome = m.get("nome").getAsString();
                    k.x = m.get("x").getAsInt();
                    k.y = m.get("y").getAsInt();
                    k.z = m.get("z").getAsInt();
                    k.dim = m.get("dim").getAsString();
                    marks.add(k);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void save() {
        try {
            JsonObject o = new JsonObject();
            JsonObject jo = new JsonObject();
            for (Map.Entry<String, Boolean> e : on.entrySet()) jo.addProperty(e.getKey(), e.getValue());
            o.add("on", jo);
            JsonObject bo = new JsonObject();
            for (Map.Entry<String, Integer> e : box.entrySet()) bo.addProperty(e.getKey(), e.getValue());
            o.add("box", bo);
            o.addProperty("fov", fov);
            o.addProperty("zoomFov", zoomFov);
            o.addProperty("pausaMin", pausaMin);
            JsonArray ja = new JsonArray();
            for (Mark m : marks) {
                JsonObject mo = new JsonObject();
                mo.addProperty("nome", m.nome);
                mo.addProperty("x", m.x);
                mo.addProperty("y", m.y);
                mo.addProperty("z", m.z);
                mo.addProperty("dim", m.dim);
                ja.add(mo);
            }
            o.add("marks", ja);
            Files.createDirectories(cfgFile().getParent());
            Files.writeString(cfgFile(), gson.toJson(o), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    public void clearMarks() {
        marks.clear();
        save();
    }

    // ---------------------------------------------------------------- teclas

    private static KeyMapping key(String n, int code) {
        return KeyBindingHelper.registerKeyBinding(Compat.newKey("key.modtexturas." + n, code));
    }

    public static void registerKeys() {
        K_ZOOM = key("zoom", GLFW.GLFW_KEY_C);
        K_HIDE = key("esconder", GLFW.GLFW_KEY_F9);
        K_SNEAK = key("agachar", GLFW.GLFW_KEY_F6);
        K_WALK = key("andar", GLFW.GLFW_KEY_F7);
        K_ATK = key("atacar", GLFW.GLFW_KEY_F8);
        K_USE = key("usar", GLFW.GLFW_KEY_F10);
        K_MARK = key("marcar", GLFW.GLFW_KEY_J);
        K_COPY = key("copiar", GLFW.GLFW_KEY_K);
        K_CHAT = key("limpar", GLFW.GLFW_KEY_END);
    }

    // ---------------------------------------------------------------- estado

    private boolean zooming = false;
    private int fovBackup = 70;
    private double sensBackup = 0.5;
    private boolean sneakOn, walkOn, atkOn, useOn;
    private boolean wasDead = false;
    private String deathText = null;
    private double px, py, pz;
    private boolean havePrev = false;
    private double speed = 0;
    private final long sessionStart = System.currentTimeMillis();
    private final java.util.HashMap<String, Long> lastWarn = new java.util.HashMap<>();
    private long lastNightDay = -1;
    private long lastBreak = System.currentTimeMillis();

    // FPS e CPS (contados no desenho)
    private int frames, fps;
    private long fpsAt = System.currentTimeMillis();
    private final ArrayDeque<Long> clickL = new ArrayDeque<>(), clickR = new ArrayDeque<>();
    private boolean prevL, prevR;

    private static String dimTag(Minecraft mc) {
        String s = String.valueOf(mc.level.dimension()).toLowerCase();
        if (s.contains("nether")) return "nether";
        if (s.contains("end")) return "end";
        return "overworld";
    }

    private void warn(LocalPlayer p, String id, long cooldownMs, String msg, ChatFormatting c) {
        long now = System.currentTimeMillis();
        Long last = lastWarn.get(id);
        if (last != null && now - last < cooldownMs) return;
        lastWarn.put(id, now);
        p.displayClientMessage(Component.literal("⚠ " + msg).withStyle(c), true);
    }

    private static int countOf(LocalPlayer p, net.minecraft.world.item.Item item) {
        int n = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(item)) n += s.getCount();
        }
        return n;
    }

    /** Poe as particulas no minimo sem citar o tipo (ele mudou de pacote entre versoes). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void particlesMin(Minecraft mc) {
        try {
            var opt = mc.options.particles();
            Object cur = opt.get();
            if (cur instanceof Enum<?> e && !e.name().equals("MINIMAL")) {
                for (Object c : e.getDeclaringClass().getEnumConstants()) {
                    if (((Enum<?>) c).name().equals("MINIMAL")) {
                        ((OptionInstance) opt).set(c);
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- tick

    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            havePrev = false;
            zooming = false;
            sneakOn = walkOn = atkOn = useOn = false;
            return;
        }
        boolean free = mc.screen == null;

        // velocidade
        if (havePrev) {
            double d = Math.sqrt((p.getX() - px) * (p.getX() - px) + (p.getY() - py) * (p.getY() - py) + (p.getZ() - pz) * (p.getZ() - pz));
            speed = speed * 0.7 + (d * 20) * 0.3;
        }
        px = p.getX();
        py = p.getY();
        pz = p.getZ();
        havePrev = true;

        // morte
        boolean dead = mc.screen instanceof DeathScreen;
        if (dead && !wasDead) {
            deathText = (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY()) + " " + (int) Math.floor(p.getZ());
            if (is("morte")) {
                p.displayClientMessage(Component.literal("Você morreu em " + deathText + " (" + dimTag(mc) + ")").withStyle(ChatFormatting.RED), false);
            }
        }
        wasDead = dead;

        // ---- teclas de acao
        while (K_MARK != null && K_MARK.consumeClick()) {
            if (free && is("marcas")) {
                Mark m = new Mark();
                m.nome = "Local " + (marks.size() + 1);
                m.x = (int) Math.floor(p.getX());
                m.y = (int) Math.floor(p.getY());
                m.z = (int) Math.floor(p.getZ());
                m.dim = dimTag(mc);
                marks.add(m);
                save();
                p.displayClientMessage(Component.literal(m.nome + " marcado em " + m.x + " " + m.y + " " + m.z).withStyle(ChatFormatting.GREEN), false);
            }
        }
        while (K_COPY != null && K_COPY.consumeClick()) {
            if (free && is("copiar")) {
                String t = (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY()) + " " + (int) Math.floor(p.getZ());
                mc.keyboardHandler.setClipboard(t);
                p.displayClientMessage(Component.literal("Coordenadas copiadas: " + t), true);
            }
        }
        while (K_CHAT != null && K_CHAT.consumeClick()) {
            if (free && is("limpar")) mc.gui.getChat().clearMessages(true);
        }
        while (K_HIDE != null && K_HIDE.consumeClick()) {
            if (free && is("esconderUI")) mc.options.hideGui = !mc.options.hideGui;
        }
        while (K_SNEAK != null && K_SNEAK.consumeClick()) {
            if (free && is("agachar")) {
                sneakOn = !sneakOn;
                if (!sneakOn) mc.options.keyShift.setDown(false);
            }
        }
        while (K_WALK != null && K_WALK.consumeClick()) {
            if (free && is("andar")) {
                walkOn = !walkOn;
                if (!walkOn) mc.options.keyUp.setDown(false);
            }
        }
        while (K_ATK != null && K_ATK.consumeClick()) {
            if (free && is("atacar")) {
                atkOn = !atkOn;
                if (!atkOn) mc.options.keyAttack.setDown(false);
            }
        }
        while (K_USE != null && K_USE.consumeClick()) {
            if (free && is("usar")) {
                useOn = !useOn;
                if (!useOn) mc.options.keyUse.setDown(false);
            }
        }
        // se a funcao for desligada no menu, solta as teclas
        if (sneakOn && !is("agachar")) {
            sneakOn = false;
            mc.options.keyShift.setDown(false);
        }
        if (walkOn && !is("andar")) {
            walkOn = false;
            mc.options.keyUp.setDown(false);
        }
        if (atkOn && !is("atacar")) {
            atkOn = false;
            mc.options.keyAttack.setDown(false);
        }
        if (useOn && !is("usar")) {
            useOn = false;
            mc.options.keyUse.setDown(false);
        }
        if (free) {
            if (sneakOn) mc.options.keyShift.setDown(true);
            if (walkOn) mc.options.keyUp.setDown(true);
            if (atkOn) mc.options.keyAttack.setDown(true);
            if (useOn) mc.options.keyUse.setDown(true);
            if (is("sprint") && mc.options.keyUp.isDown() && !p.isShiftKeyDown()) mc.options.keySprint.setDown(true);
        }

        // ---- visao e opcoes
        boolean zoomHeld = free && is("zoom") && K_ZOOM != null && K_ZOOM.isDown();
        if (zoomHeld && !zooming) {
            fovBackup = mc.options.fov().get();
            sensBackup = mc.options.sensitivity().get();
            zooming = true;
        }
        if (zooming) {
            if (zoomHeld) {
                if (mc.options.fov().get() != zoomFov) mc.options.fov().set(zoomFov);
                mc.options.sensitivity().set(sensBackup * 0.4);
            } else {
                mc.options.fov().set(fovBackup);
                mc.options.sensitivity().set(sensBackup);
                zooming = false;
            }
        } else if (is("fov") && mc.options.fov().get() != fov) {
            mc.options.fov().set(fov);
        }
        if (is("semBobbing") && mc.options.bobView().get()) mc.options.bobView().set(false);
        if (is("particulas")) particlesMin(mc);
        if (is("fpsLivre") && mc.options.framerateLimit().get() != 260) mc.options.framerateLimit().set(260);
        if (is("vsync") && mc.options.enableVsync().get()) mc.options.enableVsync().set(false);
        if (is("pulo") && !mc.options.autoJump().get()) mc.options.autoJump().set(true);

        // visao noturna (so visual): marcamos o nosso efeito pela duracao enorme
        MobEffectInstance nv = p.getEffect(MobEffects.NIGHT_VISION);
        boolean ours = nv != null && nv.getDuration() > 200000;
        if (is("noturna")) {
            if (nv == null) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 999999, 0, false, false));
        } else if (ours) {
            p.removeEffect(MobEffects.NIGHT_VISION);
        }

        // ---- Box PvP: alvo, anel, clima e hora
        LivingEntity tg = currentTarget(mc);
        if (tg != null && bo("anel")) ring(mc, tg);
        if (tg != null && bo("anelHit")) {
            if (tg.hurtTime > lastHurt) {
                for (int i = 0; i < 12; i++) {
                    mc.level.addParticle(ParticleTypes.CRIT, tg.getX(), tg.getY() + tg.getBbHeight() * 0.6, tg.getZ(),
                            (Math.random() - 0.5) * 0.6, Math.random() * 0.4, (Math.random() - 0.5) * 0.6);
                }
            }
            lastHurt = tg.hurtTime;
        } else {
            lastHurt = 0;
        }
        if (bo("clima")) {
            mc.level.setRainLevel(0f);
            mc.level.setThunderLevel(0f);
        }
        if (bo("hora")) Compat.setTime(mc.level, HORAS[Math.floorMod(b("horaVal"), HORAS.length)]);

        // ---- avisos
        if (free && !dead && p.isAlive()) {
            long now = System.currentTimeMillis();
            if (is("vida") && p.getHealth() <= 6f) warn(p, "vida", 20000, "Vida baixa!", ChatFormatting.RED);
            if (is("fome") && p.getFoodData().getFoodLevel() <= 6) warn(p, "fome", 30000, "Você está com fome!", ChatFormatting.GOLD);
            if (is("invcheio") && p.getInventory().getFreeSlot() < 0) warn(p, "inv", 30000, "Inventário cheio!", ChatFormatting.YELLOW);
            if (is("totem") && !p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) warn(p, "totem", 60000, "Sem totem na mão secundária!", ChatFormatting.YELLOW);
            if (is("durab")) {
                ItemStack[] ss = {p.getMainHandItem(), p.getItemBySlot(EquipmentSlot.HEAD), p.getItemBySlot(EquipmentSlot.CHEST),
                        p.getItemBySlot(EquipmentSlot.LEGS), p.getItemBySlot(EquipmentSlot.FEET)};
                for (ItemStack s : ss) {
                    if (!s.isEmpty() && s.isDamageableItem() && s.getMaxDamage() - s.getDamageValue() < s.getMaxDamage() * 0.10) {
                        warn(p, "durab", 30000, s.getHoverName().getString() + " quase quebrando!", ChatFormatting.RED);
                        break;
                    }
                }
            }
            if (is("noite")) {
                long t = mc.level.getDayTime();
                long day = t / 24000L;
                long tod = t % 24000L;
                if (tod >= 12500 && tod < 13500 && lastNightDay != day) {
                    lastNightDay = day;
                    p.displayClientMessage(Component.literal("Anoiteceu! Hora de dormir.").withStyle(ChatFormatting.AQUA), true);
                }
            }
            if (is("pausa") && now - lastBreak > pausaMin * 60000L) {
                lastBreak = now;
                p.displayClientMessage(Component.literal("Você joga há um tempo. Que tal uma pausa?").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
        if (!is("pausa")) lastBreak = System.currentTimeMillis();
    }

    // ---------------------------------------------------------------- alvo

    private LivingEntity target;
    private long targetAt;
    private float shownHp;
    private int lastHurt;

    private LivingEntity currentTarget(Minecraft mc) {
        long now = System.currentTimeMillis();
        LivingEntity c = mc.crosshairPickEntity instanceof LivingEntity le && le != mc.player ? le : null;
        if (c != null) {
            if (c != target) shownHp = c.getHealth();
            target = c;
            targetAt = now;
        } else if (target != null && (target.isRemoved() || !target.isAlive() || now - targetAt > 2500)) {
            target = null;
        }
        return target;
    }

    private void ring(Minecraft mc, LivingEntity t) {
        ParticleOptions[] cores = {ParticleTypes.END_ROD, ParticleTypes.FLAME, ParticleTypes.SOUL_FIRE_FLAME,
                ParticleTypes.HAPPY_VILLAGER, ParticleTypes.ELECTRIC_SPARK, ParticleTypes.HEART, ParticleTypes.CHERRY_LEAVES};
        ParticleOptions po = cores[Math.floorMod(b("anelCor"), cores.length)];
        int est = b("anelEst");
        long gt = mc.level.getGameTime();
        double ang = gt * 0.35;
        double r = t.getBbWidth() * 0.7 + 0.25;
        double hh = t.getBbHeight();
        for (int i = 0; i < 3; i++) {
            double a = ang + i * Math.PI * 2 / 3;
            double x = t.getX() + Math.cos(a) * r, z = t.getZ() + Math.sin(a) * r;
            if (est == 2) {
                mc.level.addParticle(po, x, t.getY() + ((gt % 30) / 30.0) * hh, z, 0, 0, 0);
            } else {
                mc.level.addParticle(po, x, t.getY() + 0.1, z, 0, 0, 0);
                if (est == 1) mc.level.addParticle(po, x, t.getY() + hh * 0.95, z, 0, 0, 0);
            }
        }
    }

    private static int hpColor(float f) {
        return f > 0.6f ? 0xFF55E060 : f > 0.3f ? 0xFFFFD34D : 0xFFFF5555;
    }

    /** Painel do alvo (cabeca, nome, vida, distancia). Usado no jogo e na previa do menu. */
    public void drawTarget(GuiGraphics g, Minecraft mc, LivingEntity t, int x, int y) {
        boolean arm = bo("alvoArm");
        ItemStack[] pieces = {t.getItemBySlot(EquipmentSlot.HEAD), t.getItemBySlot(EquipmentSlot.CHEST),
                t.getItemBySlot(EquipmentSlot.LEGS), t.getItemBySlot(EquipmentSlot.FEET)};
        boolean anyArm = false;
        for (ItemStack st : pieces) if (!st.isEmpty()) anyArm = true;
        int w = 158 + (arm && anyArm ? 70 : 0), h = 38;
        int accent = Variantes.ACCENTS[Variantes.I.accent];
        g.fill(x + 1, y, x + w - 1, y + h, 0xB0101010);
        g.fill(x, y + 1, x + w, y + h - 1, 0xB0101010);
        g.fill(x + 1, y, x + w - 1, y + 1, 0xFF000000 | accent);
        float hp = t.getHealth(), max = Math.max(1f, t.getMaxHealth());
        shownHp += (hp - shownHp) * 0.15f;
        if (Math.abs(shownHp - hp) < 0.05f) shownHp = hp;
        // cabeca
        if (t instanceof AbstractClientPlayer ap) {
            Compat.drawHead(g, ap, x + 5, y + 5, 28);
        } else {
            g.fill(x + 5, y + 5, x + 33, y + 33, 0xFF3A3A3A);
            String l = t.getName().getString();
            g.drawString(mc.font, l.isEmpty() ? "?" : l.substring(0, 1).toUpperCase(), x + 16, y + 15, 0xFFFFFFFF);
        }
        // nome
        String nome = t.getName().getString();
        while (nome.length() > 1 && mc.font.width(nome) > 100) nome = nome.substring(0, nome.length() - 1);
        g.drawString(mc.font, nome, x + 38, y + 5, 0xFFFFFFFF);
        // vantagem de vida
        LocalPlayer me = mc.player;
        if (me != null && me != t) {
            boolean ahead = me.getHealth() + me.getAbsorptionAmount() >= hp;
            g.drawString(mc.font, ahead ? "▲" : "▼", x + w - 12, y + 5, ahead ? 0xFF55E060 : 0xFFFF5555);
        }
        // barra de vida
        int bx = x + 38, by2 = y + 17, bw = 112;
        g.fill(bx, by2, bx + bw, by2 + 6, 0xA0000000);
        int fw = (int) (bw * Math.max(0f, Math.min(1f, shownHp / max)));
        g.fill(bx, by2, bx + fw, by2 + 6, hpColor(hp / max));
        g.fill(bx, by2, bx + fw, by2 + 1, 0x40FFFFFF);
        // textos
        if (bo("alvoVida")) g.drawString(mc.font, "♥ " + (Math.round(hp * 10f) / 10f) + "/" + (int) max, x + 38, y + 26, 0xFFFF8080);
        if (bo("alvoDist") && me != null) {
            String d = String.format("%.1f m", me.distanceTo(t));
            g.drawString(mc.font, d, x + 152 - mc.font.width(d), y + 26, 0xFFB0E0FF);
        }
        // armadura
        if (arm && anyArm) {
            int ax = x + 158;
            for (ItemStack st : pieces) {
                if (!st.isEmpty()) g.renderItem(st, ax, y + 11);
                ax += 17;
            }
        }
    }

    private void invHud(GuiGraphics g, Minecraft mc, LocalPlayer p, int w, int h) {
        boolean hot = bo("invHot");
        int cell = 18, pad = 4;
        int pw = 9 * cell + pad * 2, ph = (hot ? 4 : 3) * cell + pad * 2 + (hot ? 3 : 0);
        int pos = b("invPos");
        int x = pos == 1 ? w - pw - 4 : 4;
        int y = pos == 2 ? h - ph - 28 : h / 2 - ph / 2;
        g.fill(x, y, x + pw, y + ph, 0x90101010);
        int accent = Variantes.ACCENTS[Variantes.I.accent];
        g.fill(x, y, x + pw, y + 1, 0xFF000000 | accent);
        var inv = p.getInventory();
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int sx = x + pad + c * cell, sy = y + pad + r * cell;
                g.fill(sx, sy, sx + cell - 1, sy + cell - 1, 0x60000000);
                ItemStack st = inv.getItem(9 + r * 9 + c);
                if (!st.isEmpty()) {
                    g.renderItem(st, sx + 1, sy + 1);
                    g.renderItemDecorations(mc.font, st, sx + 1, sy + 1);
                }
            }
        }
        if (hot) {
            int sy = y + pad + 3 * cell + 3;
            for (int c = 0; c < 9; c++) {
                int sx = x + pad + c * cell;
                ItemStack st = inv.getItem(c);
                boolean sel = !st.isEmpty() && st == p.getMainHandItem();
                g.fill(sx, sy, sx + cell - 1, sy + cell - 1, sel ? (0x90000000 | (accent & 0xFFFFFF)) : 0x60000000);
                if (!st.isEmpty()) {
                    g.renderItem(st, sx + 1, sy + 1);
                    g.renderItemDecorations(mc.font, st, sx + 1, sy + 1);
                }
            }
        }
    }

    // ---------------------------------------------------------------- HUD

    private static String two(int v) {
        return v < 10 ? "0" + v : String.valueOf(v);
    }

    private static String mmss(int ticks) {
        int s = ticks / 20;
        return (s / 60) + ":" + two(s % 60);
    }

    private static int durColor(int left, int max) {
        float f = max <= 0 ? 1f : (float) left / max;
        return f > 0.5f ? 0xFF55FF55 : f > 0.2f ? 0xFFFFD34D : 0xFFFF5555;
    }

    private void line(GuiGraphics g, Minecraft mc, String s, int x, int y, int color) {
        int w = mc.font.width(s);
        g.fill(x - 2, y - 1, x + w + 2, y + 9, 0x70000000);
        g.drawString(mc.font, s, x, y, color);
    }

    private void iconRow(GuiGraphics g, Minecraft mc, ItemStack st, String text, int x, int y, int color) {
        g.renderItem(st, x, y);
        int w = mc.font.width(text);
        g.fill(x + 17, y + 3, x + 17 + w + 4, y + 13, 0x70000000);
        g.drawString(mc.font, text, x + 19, y + 4, color);
    }

    public void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        frames++;
        if (now - fpsAt >= 1000) {
            fps = frames;
            frames = 0;
            fpsAt = now;
        }
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.options.hideGui) return;

        // CPS
        if (is("cps")) {
            long win = GLFW.glfwGetCurrentContext();
            if (win != 0 && mc.screen == null) {
                boolean l = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
                boolean r = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
                if (l && !prevL) clickL.addLast(now);
                if (r && !prevR) clickR.addLast(now);
                prevL = l;
                prevR = r;
            }
            while (!clickL.isEmpty() && now - clickL.peekFirst() > 1000) clickL.pollFirst();
            while (!clickR.isEmpty() && now - clickR.peekFirst() > 1000) clickR.pollFirst();
        }

        List<String> lines = new ArrayList<>();
        List<Integer> cols = new ArrayList<>();
        if (is("fps")) add(lines, cols, "FPS " + fps, fps >= 60 ? 0xFF55FF55 : fps >= 30 ? 0xFFFFD34D : 0xFFFF5555);
        if (is("coords")) add(lines, cols, "XYZ " + (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY()) + " " + (int) Math.floor(p.getZ()), 0xFFFFFFFF);
        if (is("dir")) {
            float yaw = Mth.wrapDegrees(p.getYRot());
            String[] d = {"S", "SO", "O", "NO", "N", "NL", "L", "SL"};
            int idx = Math.floorMod(Math.round(yaw / 45f), 8);
            add(lines, cols, "Dir " + d[idx] + " (" + (int) Mth.wrapDegrees(yaw + 180) + "°)", 0xFFFFFFFF);
        }
        if (is("hora")) {
            long t = mc.level.getDayTime();
            int h = (int) (((t % 24000L) / 1000 + 6) % 24);
            int m = (int) ((t % 1000L) * 60 / 1000);
            add(lines, cols, "Jogo " + two(h) + ":" + two(m), 0xFFFFE9A0);
        }
        if (is("relogio")) add(lines, cols, "Hora " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), 0xFFE2E2E2);
        if (is("ping")) {
            int lat = -1;
            try {
                var con = mc.getConnection();
                if (con != null) {
                    var info = con.getPlayerInfo(p.getUUID());
                    if (info != null) lat = info.getLatency();
                }
            } catch (Throwable ignored) {
            }
            add(lines, cols, lat < 0 ? "Ping --" : "Ping " + lat + " ms", lat < 0 ? 0xFFA8A8A8 : lat < 80 ? 0xFF55FF55 : lat < 200 ? 0xFFFFD34D : 0xFFFF5555);
        }
        if (is("cps")) add(lines, cols, "CPS " + clickL.size() + " | " + clickR.size(), 0xFFFFFFFF);
        if (is("vel")) add(lines, cols, String.format("Vel %.1f b/s", speed), 0xFFFFFFFF);
        if (is("vidafome")) {
            add(lines, cols, "Vida " + (int) Math.ceil(p.getHealth()) + (p.getAbsorptionAmount() > 0 ? " +" + (int) Math.ceil(p.getAbsorptionAmount()) : "")
                    + " | Fome " + p.getFoodData().getFoodLevel(), 0xFFFF8080);
        }
        if (is("xp")) add(lines, cols, "XP nível " + p.experienceLevel, 0xFF80FF20);
        if (is("mem")) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
            add(lines, cols, "RAM " + used + "/" + (rt.maxMemory() / 1048576L) + " MB", 0xFFE2E2E2);
        }
        if (is("servidor")) {
            ServerData sd = mc.getCurrentServer();
            add(lines, cols, sd == null ? "Um jogador" : String.valueOf(sd.ip), 0xFFE2E2E2);
        }
        if (is("sessao")) add(lines, cols, "Jogando há " + ((now - sessionStart) / 60000L) + " min", 0xFFE2E2E2);
        if (is("dia")) add(lines, cols, "Dia " + (mc.level.getDayTime() / 24000L + 1), 0xFFFFE9A0);
        if (is("luz")) {
            int luz = mc.level.getMaxLocalRawBrightness(p.blockPosition());
            add(lines, cols, "Luz " + luz + (luz <= 7 ? " (monstros)" : ""), luz <= 7 ? 0xFFFF8080 : 0xFFFFFFFF);
        }
        if (is("recarga")) {
            int pc = Math.round(p.getAttackStrengthScale(0f) * 100f);
            add(lines, cols, "Ataque " + pc + "%", pc >= 100 ? 0xFF55FF55 : 0xFFFFD34D);
        }
        if (is("mirabloco") && mc.hitResult instanceof BlockHitResult bh && bh.getType() == HitResult.Type.BLOCK) {
            add(lines, cols, "Bloco: " + mc.level.getBlockState(bh.getBlockPos()).getBlock().getName().getString(), 0xFFFFFFFF);
        }
        if (is("miramob") && mc.crosshairPickEntity instanceof LivingEntity le) {
            add(lines, cols, le.getName().getString() + " " + (int) Math.ceil(le.getHealth()) + "/" + (int) Math.ceil(le.getMaxHealth()), 0xFFFF8080);
        }
        if (is("marcas") && !marks.isEmpty()) {
            String dim = dimTag(mc);
            Mark best = null;
            double bd = Double.MAX_VALUE;
            for (Mark m : marks) {
                if (!m.dim.equals(dim)) continue;
                double dx = m.x + 0.5 - p.getX(), dz = m.z + 0.5 - p.getZ();
                double dd = dx * dx + dz * dz;
                if (dd < bd) {
                    bd = dd;
                    best = m;
                }
            }
            if (best != null) {
                double dx = best.x + 0.5 - p.getX(), dz = best.z + 0.5 - p.getZ();
                float tyaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                float rel = Mth.wrapDegrees(tyaw - p.getYRot());
                String[] ar = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
                add(lines, cols, best.nome + " " + ar[Math.floorMod(Math.round(rel / 45f), 8)] + " " + (int) Math.sqrt(bd) + "m", 0xFF7FFFD4);
            }
        }
        if (is("morte") && deathText != null) add(lines, cols, "Morte: " + deathText, 0xFFFF8080);
        if (is("efeitos")) {
            for (MobEffectInstance e : p.getActiveEffects()) {
                String nome;
                try {
                    nome = I18n.get(e.getDescriptionId());
                } catch (Throwable t) {
                    nome = "Efeito";
                }
                int amp = e.getAmplifier() + 1;
                String tempo = e.getDuration() > 100000 ? "∞" : mmss(e.getDuration());
                add(lines, cols, nome + (amp > 1 ? " " + amp : "") + " " + tempo, 0xFFB0E0FF);
            }
        }
        int y = 4;
        for (int i = 0; i < lines.size(); i++) {
            line(g, mc, lines.get(i), 4, y, cols.get(i));
            y += 10;
        }

        int w = g.guiWidth(), h = g.guiHeight();

        // armadura e mao (lado direito)
        int ry = 62;
        if (is("armadura")) {
            EquipmentSlot[] sl = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (EquipmentSlot s : sl) {
                ItemStack st = p.getItemBySlot(s);
                if (st.isEmpty()) continue;
                String t = st.isDamageableItem() ? (st.getMaxDamage() - st.getDamageValue()) + "/" + st.getMaxDamage() : "";
                int c = st.isDamageableItem() ? durColor(st.getMaxDamage() - st.getDamageValue(), st.getMaxDamage()) : 0xFFFFFFFF;
                int tw = mc.font.width(t) + 21;
                iconRow(g, mc, st, t, w - tw - 4, ry, c);
                ry += 18;
            }
        }
        if (is("mao")) {
            ItemStack st = p.getMainHandItem();
            if (!st.isEmpty()) {
                String t = st.isDamageableItem() ? (st.getMaxDamage() - st.getDamageValue()) + "/" + st.getMaxDamage() : "x" + countOf(p, st.getItem());
                int c = st.isDamageableItem() ? durColor(st.getMaxDamage() - st.getDamageValue(), st.getMaxDamage()) : 0xFFFFFFFF;
                int tw = mc.font.width(t) + 21;
                iconRow(g, mc, st, t, w - tw - 4, ry, c);
            }
        }

        // HUD do alvo
        if (bo("alvo")) {
            LivingEntity tg = currentTarget(mc);
            if (tg != null) {
                int pos = b("alvoPos");
                int tw = 158 + (bo("alvoArm") ? 70 : 0);
                int tx = w / 2 - Math.min(tw, 228) / 2;
                int ty = pos == 0 ? h / 2 - 70 : pos == 1 ? h / 2 + 30 : 10;
                drawTarget(g, mc, tg, tx, ty);
            }
        }
        if (bo("inv")) invHud(g, mc, p, w, h);

        // contadores (canto de baixo, a esquerda)
        int cx = 4;
        cx = counter(g, mc, p, "totens", Items.TOTEM_OF_UNDYING, cx, h - 22);
        cx = counter(g, mc, p, "perolas", Items.ENDER_PEARL, cx, h - 22);
        cx = counter(g, mc, p, "macas", Items.GOLDEN_APPLE, cx, h - 22);
        counter(g, mc, p, "flechas", Items.ARROW, cx, h - 22);
    }

    private int counter(GuiGraphics g, Minecraft mc, LocalPlayer p, String id, net.minecraft.world.item.Item item, int x, int y) {
        if (!is(id)) return x;
        int n = countOf(p, item);
        String t = String.valueOf(n);
        iconRow(g, mc, new ItemStack(item), t, x, y, n == 0 ? 0xFFFF5555 : 0xFFFFFFFF);
        return x + 17 + mc.font.width(t) + 12;
    }

    private static void add(List<String> lines, List<Integer> cols, String s, int c) {
        lines.add(s);
        cols.add(c);
    }
}
