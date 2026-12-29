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
            new F("nether", 0, "Coordenadas Nether/Overworld", "Mostra a coordenada equivalente na outra dimensão (÷8 ou ×8)."),
            new F("chunk", 0, "Chunk", "Em qual chunk você está e a posição dentro dele."),
            new F("bioma", 0, "Bioma", "O nome do bioma onde você está."),
            new F("perigo", 0, "Monstros por perto", "Quantos monstros estão a até 12 blocos e o mais próximo."),
            new F("hitbox", 1, "Hitbox dos jogadores", "Mostra as caixas de acerto (igual F3+B do jogo, mas num botão). Só visual."),
            new F("combo", 0, "Combo", "Golpes seguidos sem levar dano."),
            new F("teclas", 0, "Teclas (WASD)", "Mostra W A S D e pulo apertados."),
            new F("satur", 0, "Saturação", "A saturação escondida da fome."),
            new F("tnt", 0, "Timer de TNT", "Segundos que faltam pro TNT aceso mais perto explodir."),
            new F("hitmarker", 0, "Marcador de acerto", "Um X no centro da mira quando você acerta (vermelho ao matar)."),
            new F("grafico", 0, "Gráfico de desempenho", "Gráfico do tempo de cada quadro, FPS médio e 1% low."),
            new F("ilha", 0, "Ilha da música", "Pílula no topo com a música do Mod Música e a barra de progresso."),
            new F("servOcultar", 0, "Esconder endereço do servidor", "Troca o endereço do servidor por ••• (bom pra gravar vídeo)."),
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
            new F("chuva", 3, "Começou a chover", "Avisa quando começa chuva ou tempestade."),
            new F("queda", 3, "Queda perigosa", "Avisa quando você está caindo de muito alto."),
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

    public static final String[] BOX_TABS = {"Alvo", "Anel", "Inventário", "Clima e hora", "Abates", "Paisagem", "Cosméticos", "3D Real", "Mão 3D", "Gravar tela", "Danças", "Estilo do HUD", "Estilo do menu", "Mira", "Avisos de combate"};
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
                    new Opt("horaVal", "Hora", new String[]{"Amanhecer", "Meio-dia", "Pôr do sol", "Noite", "Madrugada"}, 1)},
            {new Opt("kill", "Animação de abate (só no seu jogo)", null, 1),
                    new Opt("killAnim", "Animação", new String[]{"Sumir no ar", "Tubarão", "Atropelado", "Raio", "Alma subindo", "Anjo e demônio", "Samurai", "Kamehameha", "Naruto: tronco", "Super Saiyajin", "Chidori", "One Punch", "Death Note", "Bigorna", "Estrelinhas", "TNT cartoon", "Buraco no chão", "Balão", "Creeper", "Warden", "Enderman", "Herobrine", "Jumpscare", "Dark Souls", "Mario", "Fortnite", "Fatality", "Among Us", "Headshot", "Pokébola", "Thanos", "Sub-Zero", "Meteoro", "Buraco negro", "Aleatória"}, 34),
                    new Opt("killWho", "Contra quem", new String[]{"Só jogadores", "Jogadores e mobs"}, 0),
                    new Opt("killTxt", "Texto ABATE na tela", null, 1),
                    new Opt("killSom", "Sons da animação", null, 1),
                    new Opt("killTest", "Testar agora (boneco falso)", new String[]{"Toque aqui"}, 0)},
            {new Opt("scene", "Filtro de cor", Scene.FILTERS, 0),
                    new Opt("sceneInt", "Intensidade do filtro", Scene.INT, 1),
                    new Opt("sceneVig", "Bordas escuras (vinheta)", null, 0),
                    new Opt("sceneFx", "Ambiente", Scene.FX, 0),
                    new Opt("sceneDen", "Quantidade do ambiente", Scene.DEN, 1)},
            {new Opt("cAura", "Aura", Cosmetics.AURA, 0),
                    new Opt("cHead", "Cabeça (coroa, halo)", Cosmetics.HEAD, 0),
                    new Opt("cBack", "Costas (asas, capa)", Cosmetics.BACK, 0),
                    new Opt("cTrail", "Rastro nos passos", Cosmetics.TRAIL, 0)},
            {new Opt("c3Head", "Cabeça 3D (toque no nome pula 5)", Cosmetics3D.HEAD_N, 0),
                    new Opt("c3Back", "Costas 3D (asas, capas, espadas...)", Cosmetics3D.BACK_N, 0),
                    new Opt("c3Aura", "Aura 3D", Cosmetics3D.AURA_N, 0),
                    new Opt("c3Flip", "Virar 180° (se estiver de costas)", null, 0),
                    new Opt("c3Adj", "Ajuste de altura", Cosmetics3D.ADJ, 2)},
            {new Opt("c3Hand", "Item 3D na mão (toque no nome pula 5)", Cosmetics3D.HAND_N, 0),
                    new Opt("c3Side", "Qual mão", Cosmetics3D.SIDE, 0),
                    new Opt("c3Flip", "Virar 180° (se estiver de costas)", null, 0),
                    new Opt("c3Adj", "Ajuste de altura", Cosmetics3D.ADJ, 2)},
            {new Opt("recOn", "Gravando agora (tecla F8)", null, 0),
                    new Opt("recFps", "Quadros por segundo", Recorder.FPS_N, 1),
                    new Opt("recScale", "Tamanho do vídeo", Recorder.SCALE_N, 0),
                    new Opt("recQ", "Qualidade", Recorder.Q_N, 1),
                    new Opt("recDl", "Copiar pra pasta Download ao parar", null, 1),
                    new Opt("recHud", "Mostrar REC na tela", null, 1)},
            {new Opt("danMusic", "Música de fundo nas danças", null, 1),
                    new Opt("danVol", "Volume da música", new String[]{"25%", "50%", "75%", "100%"}, 2),
                    new Opt("danSrc", "Música das danças", new String[]{"Do mod (original)", "Mod Música (as suas)"}, 0),
                    new Opt("danBpm", "Batida (BPM)", new String[]{"Automática", "70", "80", "90", "100", "110", "120", "130", "140", "150", "160", "170", "180"}, 0)},
            {new Opt("hudSt", "Estilo global do HUD", null, 0),
                    new Opt("hudBg", "Cor do fundo", Util.BG_N, 0),
                    new Opt("hudBga", "Opacidade do fundo", Util.BGA_N, 2),
                    new Opt("hudBd", "Borda", new String[]{"Nenhuma", "Cor do menu", "Branca"}, 0),
                    new Opt("hudRb", "Texto arco-íris", null, 0)},
            {new Opt("menuAcc", "Cor de destaque", new String[]{"Padrão", "Vermelho", "Ciano", "Verde", "Roxo", "Dourado", "Rosa", "Azul"}, 0),
                    new Opt("menuRb", "Destaque arco-íris", null, 0),
                    new Opt("menuBgc", "Cor do fundo do menu", new String[]{"Preto", "Azul escuro", "Vinho", "Verde escuro", "Roxo escuro", "Cinza"}, 0),
                    new Opt("menuOp", "Opacidade do menu", new String[]{"60%", "75%", "90%", "100%"}, 2),
                    new Opt("menuAnim", "Animações", new String[]{"Desligadas", "Normais", "Rápidas"}, 1)},
            {new Opt("crossOn", "Mira personalizada", null, 0),
                    new Opt("crossType", "Formato", new String[]{"Cruz", "Ponto", "Círculo", "Quadrado", "Cruz com ponto", "X"}, 0),
                    new Opt("crossSize", "Tamanho", new String[]{"2", "4", "6", "8", "10", "12", "14", "16"}, 2),
                    new Opt("crossGap", "Abertura", new String[]{"0", "1", "2", "3", "4", "5", "6"}, 2),
                    new Opt("crossTh", "Espessura", new String[]{"1", "2", "3", "4"}, 0),
                    new Opt("crossCol", "Cor", Extras.COL_N, 0),
                    new Opt("crossOut", "Contorno preto", null, 1),
                    new Opt("crossDyn", "Abre ao correr", null, 0),
                    new Opt("crossTgt", "Fica vermelha no alvo", new String[]{"Não", "Sim"}, 1),
                    new Opt("crossHide", "Esconder a mira do jogo", new String[]{"Não", "Sim"}, 1)},
            {new Opt("dmgOn", "Números de dano", null, 0),
                    new Opt("dmgCol", "Cor", Extras.COL_N, 1),
                    new Opt("dmgSz", "Tamanho", new String[]{"75%", "100%", "150%", "200%"}, 1),
                    new Opt("dmgHeal", "Mostrar cura", new String[]{"Não", "Sim"}, 0),
                    new Opt("armWarn", "Aviso de armadura quebrando", null, 0),
                    new Opt("armLim", "Avisar abaixo de", new String[]{"10%", "20%", "30%"}, 1),
                    new Opt("hpLow", "Tela de vida baixa", null, 0),
                    new Opt("hpLim", "Vida baixa até", new String[]{"2 corações", "3 corações", "4 corações"}, 1),
                    new Opt("hpCol", "Cor da tela", Extras.COL_N, 1),
                    new Opt("hpPulse", "Pulsar", new String[]{"Não", "Sim"}, 1),
                    new Opt("hbGlow", "Brilho da hotbar", null, 0),
                    new Opt("hbCol", "Cor do brilho", Extras.COL_N, 3),
                    new Opt("hbOp", "Força do brilho", new String[]{"Suave", "Média", "Forte"}, 1),
                    new Opt("hbMode", "Modo", new String[]{"Fixo", "Pulsando"}, 0)}
    };
    private static final int[] HORAS = {0, 6000, 12000, 18000, 22500};

    public final Map<String, Integer> box = new LinkedHashMap<>();

    private static final Map<String, Opt> OPT_BY_ID = new java.util.HashMap<>();

    private static Opt optOf(String id) {
        if (OPT_BY_ID.isEmpty()) for (Opt[] t : BOX) for (Opt o : t) OPT_BY_ID.putIfAbsent(o.id, o);
        return OPT_BY_ID.get(id);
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
        if (o.id.equals("killTest")) {
            Kills.I.test();
            return;
        }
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
    private long biomeAt, perigoAt, quedaAt;
    private String biomeTxt = "";
    private int perigoN, perigoD;
    private int combo, lastTgtHurt, tntF = -1;
    private long tntAt;
    private long comboAt, hitAt;
    private boolean hitKill;
    private net.minecraft.world.entity.Entity lastTgt;
    private long lastNano;
    private final float[] ft = new float[90];
    private int ftN;
    private boolean wasRain;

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
            String txt = Persist.read(f);
            if (txt == null) return;
            JsonObject o = gson.fromJson(txt, JsonObject.class);
            if (o == null) return;
            if (o.has("on")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("on").entrySet()) {
                    on.put(e.getKey(), e.getValue().getAsBoolean());
                }
            }
            if (o.has("box")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("box").entrySet()) box.put(e.getKey(), e.getValue().getAsInt());
            }
            if (o.has("hud")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("hud").entrySet()) {
                    try {
                        JsonObject one = e.getValue().getAsJsonObject();
                        Hel h = new Hel();
                        h.x = one.get("x").getAsFloat();
                        h.y = one.get("y").getAsFloat();
                        h.s = one.get("s").getAsFloat();
                        h.col = one.get("c").getAsInt();
                        if (one.has("bc")) h.bgc = one.get("bc").getAsInt();
                        if (one.has("ba")) h.bga = one.get("ba").getAsInt();
                        hel.put(e.getKey(), h);
                    } catch (Exception ignored) {
                    }
                }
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
            JsonObject ho = new JsonObject();
            for (Map.Entry<String, Hel> e : hel.entrySet()) {
                JsonObject one = new JsonObject();
                one.addProperty("x", e.getValue().x);
                one.addProperty("y", e.getValue().y);
                one.addProperty("s", e.getValue().s);
                one.addProperty("c", e.getValue().col);
                one.addProperty("bc", e.getValue().bgc);
                one.addProperty("ba", e.getValue().bga);
                ho.add(e.getKey(), one);
            }
            o.add("hud", ho);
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
            Persist.write(cfgFile(), gson.toJson(o));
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
        Recorder.I.tick(mc);
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            havePrev = false;
            zooming = false;
            sneakOn = walkOn = atkOn = useOn = false;
            return;
        }
        boolean free = mc.screen == null;
        try {
            Kills.I.tick(mc);
            Scene.I.tick(mc);
            Cosmetics.I.tick(mc);
        } catch (Throwable ignored) {
        }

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
        hitboxSync(mc);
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
            if (is("chuva")) {
                boolean r = mc.level.isRaining();
                if (r && !wasRain) p.displayClientMessage(Component.literal(mc.level.isThundering() ? "Tempestade começando!" : "Começou a chover.").withStyle(ChatFormatting.AQUA), true);
                wasRain = r;
            }
            if (is("queda") && p.fallDistance > 8 && !p.isInWater() && System.currentTimeMillis() - quedaAt > 1500) {
                quedaAt = System.currentTimeMillis();
                p.displayClientMessage(Component.literal("Cuidado: queda!").withStyle(ChatFormatting.RED), true);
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

    private static final ParticleOptions[] RING_CORES = {ParticleTypes.END_ROD, ParticleTypes.FLAME, ParticleTypes.SOUL_FIRE_FLAME,
            ParticleTypes.HAPPY_VILLAGER, ParticleTypes.ELECTRIC_SPARK, ParticleTypes.HEART, ParticleTypes.CHERRY_LEAVES};

    private void ring(Minecraft mc, LivingEntity t) {
        ParticleOptions[] cores = RING_CORES;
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
            String d = tenth(me.distanceTo(t)) + " m";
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

    private void invHud(GuiGraphics g, Minecraft mc, LocalPlayer p, int x, int y) {
        boolean hot = bo("invHot");
        int cell = 18, pad = 4;
        int pw = 9 * cell + pad * 2, ph = (hot ? 4 : 3) * cell + pad * 2 + (hot ? 3 : 0);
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
        if ((bgNow >>> 24) != 0) g.fill(x - 2, y - 1, x + w + 2, y + 9, bgNow);
        if (bdNow != 0) {
            g.fill(x - 2, y - 1, x + w + 2, y, bdNow);
            g.fill(x - 2, y + 8, x + w + 2, y + 9, bdNow);
            g.fill(x - 2, y - 1, x - 1, y + 9, bdNow);
            g.fill(x + w + 1, y - 1, x + w + 2, y + 9, bdNow);
        }
        g.drawString(mc.font, s, x, y, color);
    }

    private void iconRow(GuiGraphics g, Minecraft mc, ItemStack st, String text, int x, int y, int color) {
        g.renderItem(st, x, y);
        int w = mc.font.width(text);
        g.fill(x + 17, y + 3, x + 17 + w + 4, y + 13, 0x70000000);
        g.drawString(mc.font, text, x + 19, y + 4, color);
    }

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private long clockAt = -100000;
    private String clockTxt = "";

    /** Hora real "HH:mm", refeita so a cada segundo (antes era a cada quadro). */
    private String clockText(long now) {
        if (now - clockAt >= 1000) {
            clockAt = now;
            clockTxt = LocalTime.now().format(CLOCK_FMT);
        }
        return clockTxt;
    }

    /** Numero com uma casa decimal, sem String.format (que e lento e muda com o idioma). */
    private boolean hbOn, hbWarned;

    /** Liga/desliga as hitboxes do proprio jogo (F3+B), por reflexao pra servir em todas as versoes. */
    private void hitboxSync(Minecraft mc) {
        boolean want = is("hitbox");
        if (want == hbOn) return;
        try {
            Object d = mc.getEntityRenderDispatcher();
            java.lang.reflect.Method m = d.getClass().getMethod("setRenderHitBoxes", boolean.class);
            m.invoke(d, want);
            hbOn = want;
        } catch (Throwable t) {
            hbOn = want;
            if (want && !hbWarned && mc.player != null) {
                hbWarned = true;
                mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("Nesta versão use F3+B pras hitboxes."), false);
            }
        }
    }

    private static String tenth(float v) {
        int r = Math.round(Math.abs(v) * 10f);
        return (v < 0 && r != 0 ? "-" : "") + (r / 10) + "." + (r % 10);
    }

    public void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Recorder.I.frame(mc);
        Recorder.I.drawHud(g, mc);
        long now = System.currentTimeMillis();
        frames++;
        if (now - fpsAt >= 1000) {
            fps = frames;
            frames = 0;
            fpsAt = now;
        }
        LocalPlayer p = mc.player;
        Scene.I.draw(g, mc);
        if (p == null || mc.level == null || mc.options.hideGui) return;
        Extras.hud(g, mc, p);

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

        // combo / marcador de acerto
        if (is("combo") || is("hitmarker")) {
            if (mc.crosshairPickEntity instanceof LivingEntity tg && tg != p) {
                if (tg != lastTgt) {
                    lastTgt = tg;
                    lastTgtHurt = tg.hurtTime;
                }
                if (tg.hurtTime > lastTgtHurt && tg.hurtTime >= 7) {
                    combo++;
                    comboAt = now;
                    hitAt = now;
                    hitKill = tg.getHealth() <= 0f;
                }
                lastTgtHurt = tg.hurtTime;
            } else {
                lastTgt = null;
            }
            if (p.hurtTime >= 8 || now - comboAt > 3000) combo = 0;
        }
        if (is("hitmarker") && now - hitAt < 300) {
            int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
            int col = hitKill ? 0xFFFF3030 : 0xFFFFFFFF;
            for (int i = 3; i < 8; i++) {
                g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, col);
                g.fill(cx - i - 1, cy + i, cx - i, cy + i + 1, col);
                g.fill(cx + i, cy - i - 1, cx + i + 1, cy - i, col);
                g.fill(cx - i - 1, cy - i - 1, cx - i, cy - i, col);
            }
        }
        // grafico de desempenho
        if (is("grafico")) {
            long nn = System.nanoTime();
            if (lastNano != 0) {
                float ms = (nn - lastNano) / 1e6f;
                System.arraycopy(ft, 1, ft, 0, ft.length - 1);
                ft[ft.length - 1] = ms;
                if (ftN < ft.length) ftN++;
            }
            lastNano = nn;
            if (ftN > 10) {
                float[] srt = java.util.Arrays.copyOfRange(ft, ft.length - ftN, ft.length);
                float sum = 0;
                for (float v : srt) sum += v;
                java.util.Arrays.sort(srt);
                float worst = srt[Math.max(0, (int) (srt.length * 0.99f) - 1)];
                int gx = 6, gy = g.guiHeight() - 50, gw = ft.length, gh = 30;
                g.fill(gx - 2, gy - 12, gx + gw + 2, gy + gh + 2, 0x80000000);
                g.drawString(mc.font, "FPS " + Math.round(1000f * srt.length / Math.max(1f, sum)) + " | 1% low " + Math.round(1000f / Math.max(1f, worst)), gx, gy - 10, 0xFFFFFFFF, true);
                for (int i = 0; i < ftN; i++) {
                    float v = ft[ft.length - ftN + i];
                    int h = Math.min(gh, Math.round(v * 1.2f));
                    int c = v < 17f ? 0xFF55FF55 : v < 34f ? 0xFFFFD34D : 0xFFFF5555;
                    g.fill(gx + ft.length - ftN + i, gy + gh - h, gx + ft.length - ftN + i + 1, gy + gh, c);
                }
            }
        }
        // ilha da musica (Mod Musica)
        if (is("ilha") && ExtMusic.available() && ExtMusic.playing()) {
            java.nio.file.Path mp = ExtMusic.path();
            if (mp != null) {
                String nm = String.valueOf(mp.getFileName());
                int dot = nm.lastIndexOf('.');
                if (dot > 0) nm = nm.substring(0, dot);
                if (nm.length() > 34) nm = nm.substring(0, 33) + "…";
                int w = Math.max(90, mc.font.width(nm) + 36), x0 = (g.guiWidth() - w) / 2, y0 = 4;
                g.fill(x0 + 2, y0, x0 + w - 2, y0 + 20, 0xE0000000);
                g.fill(x0, y0 + 2, x0 + w, y0 + 18, 0xE0000000);
                g.fill(x0 + 1, y0 + 1, x0 + w - 1, y0 + 19, 0xE0000000);
                g.drawString(mc.font, "♫", x0 + 8, y0 + 4, 0xFF4DE0C8, false);
                g.drawString(mc.font, nm, x0 + 22, y0 + 4, 0xFFFFFFFF, false);
                float len = ExtMusic.length();
                if (len > 1f) {
                    int bw = w - 24;
                    int pr = Math.round(bw * Math.min(1f, ExtMusic.position() / len));
                    g.fill(x0 + 12, y0 + 15, x0 + 12 + bw, y0 + 16, 0x60FFFFFF);
                    g.fill(x0 + 12, y0 + 15, x0 + 12 + pr, y0 + 16, 0xFF4DE0C8);
                }
            }
        }

        List<String> lines = new ArrayList<>();
        List<Integer> cols = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        if (is("fps")) add(lines, cols, ids, "fps", "FPS " + fps, fps >= 60 ? 0xFF55FF55 : fps >= 30 ? 0xFFFFD34D : 0xFFFF5555);
        if (is("coords")) add(lines, cols, ids, "coords", "XYZ " + (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY()) + " " + (int) Math.floor(p.getZ()), 0xFFFFFFFF);
        if (is("dir")) {
            float yaw = Mth.wrapDegrees(p.getYRot());
            String[] d = {"S", "SO", "O", "NO", "N", "NL", "L", "SL"};
            int idx = Math.floorMod(Math.round(yaw / 45f), 8);
            add(lines, cols, ids, "dir", "Dir " + d[idx] + " (" + (int) Mth.wrapDegrees(yaw + 180) + "°)", 0xFFFFFFFF);
        }
        if (is("hora")) {
            long t = mc.level.getDayTime();
            int h = (int) (((t % 24000L) / 1000 + 6) % 24);
            int m = (int) ((t % 1000L) * 60 / 1000);
            add(lines, cols, ids, "hora", "Jogo " + two(h) + ":" + two(m), 0xFFFFE9A0);
        }
        if (is("relogio")) add(lines, cols, ids, "relogio", "Hora " + clockText(now), 0xFFE2E2E2);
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
            add(lines, cols, ids, "ping", lat < 0 ? "Ping --" : "Ping " + lat + " ms", lat < 0 ? 0xFFA8A8A8 : lat < 80 ? 0xFF55FF55 : lat < 200 ? 0xFFFFD34D : 0xFFFF5555);
        }
        if (is("cps")) add(lines, cols, ids, "cps", "CPS " + clickL.size() + " | " + clickR.size(), 0xFFFFFFFF);
        if (is("vel")) add(lines, cols, ids, "vel", "Vel " + tenth((float) speed) + " b/s", 0xFFFFFFFF);
        if (is("vidafome")) {
            add(lines, cols, ids, "vidafome", "Vida " + (int) Math.ceil(p.getHealth()) + (p.getAbsorptionAmount() > 0 ? " +" + (int) Math.ceil(p.getAbsorptionAmount()) : "")
                    + " | Fome " + p.getFoodData().getFoodLevel(), 0xFFFF8080);
        }
        if (is("xp")) add(lines, cols, ids, "xp", "XP nível " + p.experienceLevel, 0xFF80FF20);
        if (is("mem")) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
            add(lines, cols, ids, "mem", "RAM " + used + "/" + (rt.maxMemory() / 1048576L) + " MB", 0xFFE2E2E2);
        }
        if (is("servidor")) {
            ServerData sd = mc.getCurrentServer();
            add(lines, cols, ids, "servidor", is("servOcultar") ? "Servidor •••••" : sd == null ? "Um jogador" : String.valueOf(sd.ip), 0xFFE2E2E2);
        }
        if (is("sessao")) add(lines, cols, ids, "sessao", "Jogando há " + ((now - sessionStart) / 60000L) + " min", 0xFFE2E2E2);
        if (is("dia")) add(lines, cols, ids, "dia", "Dia " + (mc.level.getDayTime() / 24000L + 1), 0xFFFFE9A0);
        if (is("luz")) {
            int luz = mc.level.getMaxLocalRawBrightness(p.blockPosition());
            add(lines, cols, ids, "luz", "Luz " + luz + (luz <= 7 ? " (monstros)" : ""), luz <= 7 ? 0xFFFF8080 : 0xFFFFFFFF);
        }
        if (is("recarga")) {
            int pc = Math.round(p.getAttackStrengthScale(0f) * 100f);
            add(lines, cols, ids, "recarga", "Ataque " + pc + "%", pc >= 100 ? 0xFF55FF55 : 0xFFFFD34D);
        }
        if (is("mirabloco") && mc.hitResult instanceof BlockHitResult bh && bh.getType() == HitResult.Type.BLOCK) {
            add(lines, cols, ids, "mirabloco", "Bloco: " + mc.level.getBlockState(bh.getBlockPos()).getBlock().getName().getString(), 0xFFFFFFFF);
        }
        if (is("miramob") && mc.crosshairPickEntity instanceof LivingEntity le) {
            add(lines, cols, ids, "miramob", le.getName().getString() + " " + (int) Math.ceil(le.getHealth()) + "/" + (int) Math.ceil(le.getMaxHealth()), 0xFFFF8080);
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
                add(lines, cols, ids, "marcas", best.nome + " " + ar[Math.floorMod(Math.round(rel / 45f), 8)] + " " + (int) Math.sqrt(bd) + "m", 0xFF7FFFD4);
            }
        }
        if (is("nether")) {
            String dm = mc.level.dimension().toString();
            if (dm.contains("the_nether")) add(lines, cols, ids, "nether", "Overworld XZ " + (int) Math.floor(p.getX() * 8) + " " + (int) Math.floor(p.getZ() * 8), 0xFFFFB0B0);
            else if (dm.contains("overworld")) add(lines, cols, ids, "nether", "Nether XZ " + (int) Math.floor(p.getX() / 8) + " " + (int) Math.floor(p.getZ() / 8), 0xFFFFB0B0);
        }
        if (is("chunk")) {
            int bx = (int) Math.floor(p.getX()), bz = (int) Math.floor(p.getZ());
            add(lines, cols, ids, "chunk", "Chunk " + (bx >> 4) + " " + (bz >> 4) + " (" + (bx & 15) + "," + (bz & 15) + ")", 0xFFE2E2E2);
        }
        if (is("bioma")) {
            if (now - biomeAt > 1000) {
                biomeAt = now;
                try {
                    String k = mc.level.getBiome(p.blockPosition()).unwrapKey().map(Object::toString).orElse("");
                    int sl = k.lastIndexOf("/ ");
                    k = sl >= 0 ? k.substring(sl + 2, k.length() - 1) : k;
                    int cl = k.indexOf(':');
                    biomeTxt = (cl >= 0 ? k.substring(cl + 1) : k).replace('_', ' ');
                } catch (Throwable ignored) {
                    biomeTxt = "";
                }
            }
            if (!biomeTxt.isEmpty()) add(lines, cols, ids, "bioma", "Bioma " + biomeTxt, 0xFFB0FFB0);
        }
        if (is("perigo")) {
            if (now - perigoAt > 400) {
                perigoAt = now;
                int n = 0;
                double best = 1e9;
                for (net.minecraft.world.entity.monster.Monster mo : mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, p.getBoundingBox().inflate(12))) {
                    n++;
                    best = Math.min(best, mo.distanceTo(p));
                }
                perigoN = n;
                perigoD = (int) best;
            }
            if (perigoN > 0) add(lines, cols, ids, "perigo", "Monstros " + perigoN + " (a " + perigoD + "m)", 0xFFFF6060);
        }
        if (is("combo") && combo > 0) add(lines, cols, ids, "combo", "Combo x" + combo, 0xFFFFAA33);
        if (is("teclas")) {
            var o = mc.options;
            add(lines, cols, ids, "teclas", (o.keyUp.isDown() ? "[W]" : " W ") + (o.keyLeft.isDown() ? "[A]" : " A ") + (o.keyDown.isDown() ? "[S]" : " S ")
                    + (o.keyRight.isDown() ? "[D]" : " D ") + (o.keyJump.isDown() ? "[_]" : " _ "), 0xFFFFFFFF);
        }
        if (is("satur")) add(lines, cols, ids, "satur", "Saturação " + tenth(p.getFoodData().getSaturationLevel()), 0xFFFFD34D);
        if (is("tnt")) {
            if (now - tntAt > 100) {
                tntAt = now;
                tntF = -1;
                double bd = 1e9;
                for (net.minecraft.world.entity.item.PrimedTnt t : mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.PrimedTnt.class, p.getBoundingBox().inflate(32))) {
                    double d = t.distanceTo(p);
                    if (d < bd) {
                        bd = d;
                        tntF = t.getFuse();
                    }
                }
            }
            if (tntF >= 0) add(lines, cols, ids, "tnt", "TNT " + tenth(tntF / 20f) + "s", tntF < 40 ? 0xFFFF5555 : 0xFFFFD34D);
        }
        if (is("morte") && deathText != null) add(lines, cols, ids, "morte", "Morte: " + deathText, 0xFFFF8080);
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
                add(lines, cols, ids, "efeitos", nome + (amp > 1 ? " " + amp : "") + " " + tempo, 0xFFB0E0FF);
            }
        }
        List<El> els = buildEls(mc, p, lines, cols, ids, false);
        placeAll(els, g.guiWidth(), g.guiHeight());
        for (El e : els) drawEl(g, mc, p, e);
    }

    // ---------------------------------------------------------------- editor de HUD

    /** Ajustes de um item do HUD: posicao (fracao da tela, -1 = automatica), tamanho e cor (0 = automatica). */
    public static final class Hel {
        public float x = -1f, y = -1f, s = 1f;
        public int col = 0;
        public int bgc = 0, bga = 2;
    }

    public static final String[] HCOL_N = {"Automática", "Branco", "Vermelho", "Laranja", "Amarelo", "Verde", "Ciano", "Azul", "Roxo", "Rosa", "Arco-íris"};
    public static final int[] HCOL_V = {0, 0xFFFFFFFF, 0xFFFF5555, 0xFFFFAA33, 0xFFFFE14D, 0xFF55FF55, 0xFF4DE0E0, 0xFF5588FF, 0xFFB06BFF, 0xFFFF7ACB, 1};
    public static final String[] BG_N = {"Padrão", "Sem fundo", "Preto", "Azul", "Vermelho", "Verde", "Roxo", "Branco"};
    public static final int[] BG_V = {0, 0, 0x000000, 0x1A3A8A, 0x8A1A1A, 0x1A6A2A, 0x5A1A8A, 0xFFFFFF};
    public static final String[] BGA_N = {"20%", "40%", "60%", "80%", "100%"};
    public static final String[] SZ_N = {"50%", "75%", "100%", "125%", "150%", "200%", "250%"};
    public static final float[] SZ_V = {.5f, .75f, 1f, 1.25f, 1.5f, 2f, 2.5f};
    private int bgNow = 0x70000000, bdNow = 0;

    public static int rainbow() {
        return 0xFF000000 | java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000f, 0.65f, 1f);
    }

    private static int bgArgb(int idx, int a) {
        int al = Math.min(255, 51 + a * 51);
        return (al << 24) | BG_V[idx];
    }

    /** Fundo e borda do item do HUD: o do proprio item, senao o estilo global do HUD, senao o padrao. */
    private void styleFor(Hel h) {
        bgNow = 0x70000000;
        bdNow = 0;
        boolean gs = bo("hudSt");
        if (gs) {
            int gi = b("hudBg");
            bgNow = gi == 0 ? 0x70000000 : gi == 1 ? 0 : bgArgb(gi, b("hudBga"));
            int bd = b("hudBd");
            bdNow = bd == 1 ? (0xFF000000 | (Variantes.ACCENTS[Math.max(0, Math.min(Variantes.I.accent, Variantes.ACCENTS.length - 1))] & 0xFFFFFF)) : bd == 2 ? 0xFFFFFFFF : 0;
        }
        if (h != null && h.bgc != 0) bgNow = h.bgc == 1 ? 0 : bgArgb(h.bgc, h.bga);
    }

    public final Map<String, Hel> hel = new LinkedHashMap<>();

    public Hel helOf(String id) {
        return hel.computeIfAbsent(id, k -> new Hel());
    }

    public static final int[] HCORES = {0xFFFFFFFF, 0xFFFF5555, 0xFFFFAA33, 0xFFFFE066, 0xFF55FF55, 0xFF4DE0C8,
            0xFF55C8FF, 0xFF6C7BFF, 0xFFB57AFF, 0xFFFF7AD6, 0xFFE2E2E2, 0xFF222222};

    /** Itens que o editor mexe, na ordem. */
    public static final String[][] HEL = {
            {"fps", "FPS"}, {"coords", "Coordenadas"}, {"dir", "Direção"}, {"hora", "Hora do jogo"}, {"relogio", "Hora real"},
            {"ping", "Ping"}, {"cps", "CPS"}, {"vel", "Velocidade"}, {"vidafome", "Vida e fome"}, {"xp", "XP"},
            {"mem", "Memória"}, {"servidor", "Servidor"}, {"sessao", "Tempo de jogo"}, {"dia", "Dia"}, {"luz", "Luz"},
            {"recarga", "Recarga"}, {"mirabloco", "Bloco mirado"}, {"miramob", "Mob mirado"}, {"marcas", "Locais"},
            {"morte", "Local da morte"}, {"efeitos", "Efeitos"}, {"armadura", "Armadura"}, {"mao", "Item na mão"},
            {"contadores", "Contadores"}, {"alvo", "HUD do alvo"}, {"inv", "Inventário"},
            {"nether", "Nether/Overworld"}, {"chunk", "Chunk"}, {"bioma", "Bioma"}, {"perigo", "Monstros perto"},
            {"combo", "Combo"}, {"teclas", "Teclas"}, {"satur", "Saturação"}, {"tnt", "TNT"}};

    public static String helName(String id) {
        for (String[] h : HEL) if (h[0].equals(id)) return h[1];
        return id;
    }

    /** Liga/desliga o item (os contadores ligam os quatro juntos). */
    public boolean helOn(String id) {
        if (id.equals("alvo") || id.equals("inv")) return bo(id);
        if (id.equals("contadores")) return is("totens") || is("perolas") || is("macas") || is("flechas");
        return is(id);
    }

    public void helToggle(String id) {
        if (id.equals("alvo") || id.equals("inv")) {
            box.put(id, bo(id) ? 0 : 1);
            save();
        } else if (id.equals("contadores")) {
            boolean v = !helOn(id);
            for (String c : new String[]{"totens", "perolas", "macas", "flechas"}) on.put(c, v);
            save();
        } else {
            toggle(id);
        }
    }

    public void helReset(String id) {
        hel.remove(id);
        save();
    }

    public void helResetAll() {
        hel.clear();
        save();
    }

    /** Um item do HUD pronto pra desenhar. */
    public static final class El {
        String id;
        final List<String> t = new ArrayList<>();
        final List<Integer> c = new ArrayList<>();
        final List<ItemStack> st = new ArrayList<>();
        LivingEntity tg;
        boolean horiz;
        int w, h;          // tamanho sem escala
        public float s = 1f;
        public int x, y;   // posicao na tela
        public boolean off; // so no editor: item desligado
        public int sw() { return Math.max(1, Math.round(w * s)); }
        public int sh() { return Math.max(1, Math.round(h * s)); }
        public String id() { return id; }
    }

    private static final Object[][] SAMPLE = {
            {"fps", "FPS 144", 0xFF55FF55}, {"coords", "XYZ 120 64 -310", 0xFFFFFFFF}, {"dir", "Dir N (180°)", 0xFFFFFFFF},
            {"hora", "Jogo 12:30", 0xFFFFE9A0}, {"relogio", "Hora 14:05", 0xFFE2E2E2}, {"ping", "Ping 32 ms", 0xFF55FF55},
            {"cps", "CPS 8 | 5", 0xFFFFFFFF}, {"vel", "Vel 4.3 b/s", 0xFFFFFFFF}, {"vidafome", "Vida 20 | Fome 20", 0xFFFF8080},
            {"xp", "XP nível 12", 0xFF80FF20}, {"mem", "RAM 812/4096 MB", 0xFFE2E2E2}, {"servidor", "play.servidor.com", 0xFFE2E2E2},
            {"sessao", "Jogando há 42 min", 0xFFE2E2E2}, {"dia", "Dia 7", 0xFFFFE9A0}, {"luz", "Luz 12", 0xFFFFFFFF},
            {"recarga", "Ataque 100%", 0xFF55FF55}, {"mirabloco", "Bloco: Pedra", 0xFFFFFFFF}, {"miramob", "Zumbi 20/20", 0xFFFF8080},
            {"marcas", "Casa ↑ 120m", 0xFF7FFFD4}, {"morte", "Morte: 10 64 -20", 0xFFFF8080},
            {"nether", "Nether XZ 15 -38", 0xFFFFB0B0}, {"chunk", "Chunk 7 -19 (8,3)", 0xFFE2E2E2}, {"bioma", "Bioma plains", 0xFFB0FFB0}, {"perigo", "Monstros 3 (a 7m)", 0xFFFF6060},
            {"combo", "Combo x5", 0xFFFFAA33}, {"teclas", "[W] A S D _ ", 0xFFFFFFFF}, {"satur", "Saturação 5.0", 0xFFFFD34D}, {"tnt", "TNT 2.5s", 0xFFFFD34D}};

    private void textEl(List<El> out, Minecraft mc, String id, List<String> ls, List<Integer> cs) {
        if (ls.isEmpty()) return;
        El e = new El();
        e.id = id;
        int mw = 0;
        for (int i = 0; i < ls.size(); i++) {
            e.t.add(ls.get(i));
            e.c.add(cs.get(i));
            mw = Math.max(mw, mc.font.width(ls.get(i)));
        }
        e.w = mw + 4;
        e.h = ls.size() * 10;
        out.add(e);
    }

    private El rowsEl(Minecraft mc, String id, List<ItemStack> sts, List<String> ts, List<Integer> cs) {
        if (sts.isEmpty()) return null;
        El e = new El();
        e.id = id;
        int mw = 0;
        for (int i = 0; i < sts.size(); i++) {
            e.st.add(sts.get(i));
            e.t.add(ts.get(i));
            e.c.add(cs.get(i));
            mw = Math.max(mw, 17 + mc.font.width(ts.get(i)) + 4);
        }
        e.w = mw;
        e.h = sts.size() * 18;
        return e;
    }

    /** Monta os itens do HUD. preview = true: mostra tudo com exemplos (editor), mesmo desligado. */
    public List<El> buildEls(Minecraft mc, LocalPlayer p, List<String> lines, List<Integer> cols, List<String> ids, boolean preview) {
        List<El> out = new ArrayList<>();
        if (preview) {
            for (Object[] sm : SAMPLE) {
                El e = new El();
                e.id = (String) sm[0];
                e.t.add((String) sm[1]);
                e.c.add((Integer) sm[2]);
                e.w = mc.font.width((String) sm[1]) + 4;
                e.h = 10;
                out.add(e);
            }
            List<String> l2 = new ArrayList<>(List.of("Velocidade 2 3:00", "Força 1:20"));
            textEl(out, mc, "efeitos", l2, new ArrayList<>(List.of(0xFFB0E0FF, 0xFFB0E0FF)));
        } else {
            List<String> order = new ArrayList<>();
            for (String id : ids) if (!order.contains(id)) order.add(id);
            for (String id : order) {
                List<String> ls = new ArrayList<>();
                List<Integer> cs = new ArrayList<>();
                for (int i = 0; i < ids.size(); i++) {
                    if (ids.get(i).equals(id)) {
                        ls.add(lines.get(i));
                        cs.add(cols.get(i));
                    }
                }
                textEl(out, mc, id, ls, cs);
            }
        }
        // armadura
        List<ItemStack> as = new ArrayList<>();
        List<String> at = new ArrayList<>();
        List<Integer> ac = new ArrayList<>();
        if (preview) {
            as.add(new ItemStack(Items.DIAMOND_HELMET));
            at.add("363/363");
            ac.add(0xFF55FF55);
            as.add(new ItemStack(Items.DIAMOND_CHESTPLATE));
            at.add("500/528");
            ac.add(0xFF55FF55);
        } else if (is("armadura")) {
            EquipmentSlot[] sl = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (EquipmentSlot s : sl) {
                ItemStack st = p.getItemBySlot(s);
                if (st.isEmpty()) continue;
                as.add(st);
                at.add(st.isDamageableItem() ? (st.getMaxDamage() - st.getDamageValue()) + "/" + st.getMaxDamage() : "");
                ac.add(st.isDamageableItem() ? durColor(st.getMaxDamage() - st.getDamageValue(), st.getMaxDamage()) : 0xFFFFFFFF);
            }
        }
        El ae = rowsEl(mc, "armadura", as, at, ac);
        if (ae != null) out.add(ae);
        // mao
        List<ItemStack> ms = new ArrayList<>();
        List<String> mt = new ArrayList<>();
        List<Integer> mcl = new ArrayList<>();
        if (preview) {
            ms.add(new ItemStack(Items.DIAMOND_SWORD));
            mt.add("1500/1561");
            mcl.add(0xFF55FF55);
        } else if (is("mao")) {
            ItemStack st = p.getMainHandItem();
            if (!st.isEmpty()) {
                ms.add(st);
                mt.add(st.isDamageableItem() ? (st.getMaxDamage() - st.getDamageValue()) + "/" + st.getMaxDamage() : "x" + countOf(p, st.getItem()));
                mcl.add(st.isDamageableItem() ? durColor(st.getMaxDamage() - st.getDamageValue(), st.getMaxDamage()) : 0xFFFFFFFF);
            }
        }
        El me = rowsEl(mc, "mao", ms, mt, mcl);
        if (me != null) out.add(me);
        // contadores (lado a lado)
        String[] cid = {"totens", "perolas", "macas", "flechas"};
        net.minecraft.world.item.Item[] cit = {Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.ARROW};
        El ce = new El();
        ce.id = "contadores";
        ce.horiz = true;
        int cw = 0;
        for (int i = 0; i < 4; i++) {
            if (!preview && !is(cid[i])) continue;
            int n = preview ? new int[]{2, 16, 5, 64}[i] : countOf(p, cit[i]);
            ce.st.add(new ItemStack(cit[i]));
            ce.t.add(String.valueOf(n));
            ce.c.add(n == 0 ? 0xFFFF5555 : 0xFFFFFFFF);
            cw += 17 + mc.font.width(String.valueOf(n)) + 12;
        }
        if (!ce.st.isEmpty()) {
            ce.w = cw - 8;
            ce.h = 18;
            out.add(ce);
        }
        // alvo
        if (preview || bo("alvo")) {
            LivingEntity tg = preview ? p : currentTarget(mc);
            if (tg != null) {
                El e = new El();
                e.id = "alvo";
                e.tg = tg;
                boolean any = false;
                for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    if (!tg.getItemBySlot(s).isEmpty()) any = true;
                }
                e.w = 158 + (bo("alvoArm") && any ? 70 : 0);
                e.h = 38;
                out.add(e);
            }
        }
        // inventario
        if (preview || bo("inv")) {
            El e = new El();
            e.id = "inv";
            boolean hot = bo("invHot");
            e.w = 9 * 18 + 8;
            e.h = (hot ? 4 : 3) * 18 + 8 + (hot ? 3 : 0);
            out.add(e);
        }
        for (El e : out) {
            Hel h = hel.get(e.id);
            e.s = h == null ? 1f : Mth.clamp(h.s, 0.5f, 2.5f);
            e.off = preview && !helOn(e.id);
        }
        return out;
    }

    /** Poe cada item no lugar: o que o jogador moveu fica onde ele pôs; o resto empilha sozinho. */
    public void placeAll(List<El> els, int w, int h) {
        int ty = 4, ry = 62;
        for (El e : els) {
            Hel hh = hel.get(e.id);
            if (hh != null && hh.x >= 0f && hh.y >= 0f) {
                e.x = Mth.clamp(Math.round(hh.x * w), 0, Math.max(0, w - e.sw()));
                e.y = Mth.clamp(Math.round(hh.y * h), 0, Math.max(0, h - e.sh()));
                continue;
            }
            switch (e.id) {
                case "armadura", "mao" -> {
                    e.x = w - e.sw() - 4;
                    e.y = ry;
                    ry += e.sh();
                }
                case "contadores" -> {
                    e.x = 4;
                    e.y = h - 22;
                }
                case "alvo" -> {
                    int pos = b("alvoPos");
                    e.x = w / 2 - Math.min(e.sw(), 228) / 2;
                    e.y = pos == 0 ? h / 2 - 70 : pos == 1 ? h / 2 + 30 : 10;
                }
                case "inv" -> {
                    int pos = b("invPos");
                    e.x = pos == 1 ? w - e.sw() - 4 : 4;
                    e.y = pos == 2 ? h - e.sh() - 28 : h / 2 - e.sh() / 2;
                }
                default -> {
                    e.x = 2;
                    e.y = ty;
                    ty += e.sh();
                }
            }
        }
    }

    public void drawEl(GuiGraphics g, Minecraft mc, LocalPlayer p, El e) {
        Hel hh = hel.get(e.id);
        int over = hh == null ? 0 : hh.col;
        if (over == 1 || (over == 0 && bo("hudRb"))) over = rainbow();
        styleFor(e.id.equals("alvo") || e.id.equals("inv") ? null : hh);
        Compat.pushScale(g, e.x, e.y, e.s);
        switch (e.id) {
            case "alvo" -> drawTarget(g, mc, e.tg, 0, 0);
            case "inv" -> invHud(g, mc, p, 0, 0);
            default -> {
                if (e.st.isEmpty()) {
                    for (int i = 0; i < e.t.size(); i++) line(g, mc, e.t.get(i), 2, i * 10 + 1, over != 0 ? over : e.c.get(i));
                } else if (e.horiz) {
                    int cx = 0;
                    for (int i = 0; i < e.st.size(); i++) {
                        iconRow(g, mc, e.st.get(i), e.t.get(i), cx, 0, over != 0 ? over : e.c.get(i));
                        cx += 17 + mc.font.width(e.t.get(i)) + 12;
                    }
                } else {
                    for (int i = 0; i < e.st.size(); i++) {
                        int rw = 17 + mc.font.width(e.t.get(i)) + 4;
                        iconRow(g, mc, e.st.get(i), e.t.get(i), e.w - rw, i * 18, over != 0 ? over : e.c.get(i));
                    }
                }
            }
        }
        Compat.popScale(g);
    }

    private static void add(List<String> lines, List<Integer> cols, List<String> ids, String id, String s, int c) {
        lines.add(s);
        cols.add(c);
        ids.add(id);
    }
}
