package com.modtexturas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.server.packs.repository.PackRepository;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Le as texturas e sons que vem dentro do mod, guarda o que o jogador escolheu e gera o resource pack
 * "ModTexturas-Escolhas" (na pasta resourcepacks) com as opcoes escolhidas.
 *
 * Onde colocar as opcoes no mod (assets/modtexturas/):
 *   textures/variantes/item/golden_apple/azul.png     troca a textura item/golden_apple
 *   textures/variantes/block/cobweb/teia.png          troca a textura block/cobweb
 *   sons/hit/nome/hit1.ogg (hit2, hit3)               troca o som do hit (sounds/damage/hitN.ogg)
 *   sons/crit/nome/crit1.ogg (crit2, crit3)           troca o som de critico
 */
public final class Variantes {
    public static final Variantes I = new Variantes();

    public static final String PACK_DIR = "ModTexturas-Escolhas";
    public static final String[] CATS = {"Tudo", "Espadas", "Ferramentas", "Armaduras", "Comida", "Maçãs e totem", "Outros", "Inventário", "Sons"};
    private static final String[] ORDER = {"wooden_sword", "stone_sword", "iron_sword", "golden_sword",
            "copper_sword", "diamond_sword", "netherite_sword", "golden_apple", "enchanted_golden_apple", "totem_of_undying",
            "cobweb", "white_wool", "inventory", "hit", "crit"};
    /** Onde cada grupo de som vai dentro de assets/minecraft/sounds/. */
    private static final Map<String, String> SOUND_DIR = new LinkedHashMap<>();

    static {
        SOUND_DIR.put("hit", "damage");
        SOUND_DIR.put("crit", "entity/player/attack");
    }

    public static final class Var {
        public String file;      // nome da opcao (sem .png)
        public String label;     // nome bonito
        public int w = 16, h = 16;     // tamanho da imagem
        public int fw = 16, fh = 16;   // tamanho de um quadro (texturas animadas ficam numa tira)
        public String texPath;   // caminho da textura dentro do mod (pra desenhar no menu)
        public Path src;
        public Path mcmeta;      // animacao (opcional)
        public Path alt;         // versao sem linhas (inventario)
        public List<Path> files = new ArrayList<>(); // sons
    }

    public static final class Item {
        public String tipo;      // item, block ou som
        public String id;        // golden_apple
        public String nome;      // Maçã dourada
        public int cat;          // indice em CATS
        public List<Var> vars = new ArrayList<>();

        public String key() {
            return tipo + "/" + id;
        }

        public boolean isSound() {
            return tipo.equals("som");
        }
    }

    public final List<Item> items = new ArrayList<>();
    /** O que esta aplicado agora: "item/golden_apple" -> "azul". Sem entrada = original. */
    public final Map<String, String> choice = new LinkedHashMap<>();

    // visual do menu (igual ao Mod Musica)
    public int accent = 0;
    public int bg = 0;
    public int size = 1;
    /** Inventario: mostrar as linhas dos slots (quando a imagem tem uma versao sem linhas ou da pra tirar). */
    public boolean invLines = true;

    private boolean needFirstApply = false;
    private boolean applyPending = false;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    private Path cfgFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("modtexturas.json");
    }

    private Path packDir() {
        return FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(PACK_DIR);
    }

    // ---------------------------------------------------------------- leitura

    public void load() {
        scan();
        try {
            Path f = cfgFile();
            if (Files.exists(f)) {
                JsonObject o = gson.fromJson(Files.readString(f, StandardCharsets.UTF_8), JsonObject.class);
                if (o != null && o.has("escolhas")) {
                    for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("escolhas").entrySet()) {
                        if (findVar(e.getKey(), e.getValue().getAsString()) != null) {
                            choice.put(e.getKey(), e.getValue().getAsString());
                        }
                    }
                }
                if (o != null && o.has("accent")) accent = o.get("accent").getAsInt();
                if (o != null && o.has("bg")) bg = o.get("bg").getAsInt();
                if (o != null && o.has("size")) size = o.get("size").getAsInt();
                if (o != null && o.has("invLines")) invLines = o.get("invLines").getAsBoolean();
            }
        } catch (Exception ignored) {
        }
        if (accent < 0 || accent >= ACCENTS.length) accent = 0;
        if (bg < -1 || bg >= BG_COUNT) bg = 0;
        if (size < 0 || size > 2) size = 1;
        if (!choice.isEmpty() && !Files.isDirectory(packDir())) needFirstApply = true;
    }

    public static final int BG_COUNT = 28;
    public static final int[] ACCENTS = {
            0xFF1DB954, 0xFF3B82F6, 0xFFA855F7, 0xFFEF4444, 0xFFF97316,
            0xFFEC4899, 0xFFEAB308, 0xFF06B6D4, 0xFFE5E5E5, 0xFF84CC16,
            0xFF14B8A6, 0xFF38BDF8, 0xFF6366F1, 0xFF8B5CF6, 0xFFD946EF,
            0xFFFF2D87, 0xFFBE123C, 0xFFD4A017, 0xFFC2763A, 0xFF94A3B8
    };

    public void save() {
        try {
            JsonObject o = new JsonObject();
            JsonObject esc = new JsonObject();
            for (Map.Entry<String, String> e : choice.entrySet()) esc.addProperty(e.getKey(), e.getValue());
            o.add("escolhas", esc);
            o.addProperty("accent", accent);
            o.addProperty("bg", bg);
            o.addProperty("size", size);
            o.addProperty("invLines", invLines);
            Files.createDirectories(cfgFile().getParent());
            Files.writeString(cfgFile(), gson.toJson(o), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private static String nm(Path p) {
        String s = p.getFileName().toString();
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private List<Path> list(Path dir, boolean dirs) throws IOException {
        List<Path> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir)) {
            s.filter(dirs ? Files::isDirectory : Files::isRegularFile).forEach(out::add);
        }
        out.sort(Comparator.comparing(Variantes::nm));
        return out;
    }

    private void scan() {
        items.clear();
        try {
            var mod = FabricLoader.getInstance().getModContainer("modtexturas");
            if (mod.isEmpty()) return;
            Map<String, String> nomes = new LinkedHashMap<>();
            var np = mod.get().findPath("assets/modtexturas/nomes.json");
            if (np.isPresent()) {
                try (InputStream in = Files.newInputStream(np.get())) {
                    JsonObject o = gson.fromJson(new String(in.readAllBytes(), StandardCharsets.UTF_8), JsonObject.class);
                    for (Map.Entry<String, JsonElement> e : o.entrySet()) nomes.put(e.getKey(), e.getValue().getAsString());
                }
            }
            var rp = mod.get().findPath("assets/modtexturas/textures/variantes");
            if (rp.isPresent()) {
                for (String tipo : new String[]{"item", "block", "gui"}) {
                    Path tdir = rp.get().resolve(tipo);
                    if (!Files.isDirectory(tdir)) continue;
                    for (Path idDir : list(tdir, true)) {
                        String id = nm(idDir);
                        Item it = new Item();
                        it.tipo = tipo;
                        it.id = id;
                        it.nome = nomes.getOrDefault(id, pretty(id));
                        it.cat = catOf(tipo, id);
                        for (Path png : list(idDir, false)) {
                            String fn = nm(png);
                            if (!fn.toLowerCase(Locale.ROOT).endsWith(".png")) continue;
                            if (fn.endsWith("-sem-linhas.png")) continue;
                            fn = fn.substring(0, fn.length() - 4);
                            Var v = new Var();
                            v.file = fn;
                            v.label = pretty(fn);
                            v.src = png;
                            Path mc = idDir.resolve(fn + ".png.mcmeta");
                            if (Files.isRegularFile(mc)) v.mcmeta = mc;
                            Path alt = idDir.resolve(fn + "-sem-linhas.png");
                            if (Files.isRegularFile(alt)) v.alt = alt;
                            v.texPath = "textures/variantes/" + tipo + "/" + id + "/" + fn + ".png";
                            try (InputStream in = Files.newInputStream(png)) {
                                byte[] head = in.readNBytes(24);
                                if (head.length >= 24) {
                                    v.w = ((head[16] & 255) << 24) | ((head[17] & 255) << 16) | ((head[18] & 255) << 8) | (head[19] & 255);
                                    v.h = ((head[20] & 255) << 24) | ((head[21] & 255) << 16) | ((head[22] & 255) << 8) | (head[23] & 255);
                                }
                            } catch (IOException ignored) {
                            }
                            if (v.w < 1 || v.h < 1) {
                                v.w = 16;
                                v.h = 16;
                            }
                            v.fw = v.w;
                            v.fh = (v.h > v.w && v.h % v.w == 0) ? v.w : v.h; // tira animada: mostra o 1o quadro
                            if (tipo.equals("gui")) { // inventario: mostra so o painel de 176x166
                                v.fw = Math.max(1, v.w * 176 / 256);
                                v.fh = Math.max(1, v.h * 166 / 256);
                            }
                            it.vars.add(v);
                        }
                        if (!it.vars.isEmpty()) items.add(it);
                    }
                }
            }
            var sp = mod.get().findPath("assets/modtexturas/sons");
            if (sp.isPresent()) {
                for (Path gDir : list(sp.get(), true)) {
                    String grupo = nm(gDir);
                    if (!SOUND_DIR.containsKey(grupo)) continue;
                    Item it = new Item();
                    it.tipo = "som";
                    it.id = grupo;
                    it.nome = nomes.getOrDefault(grupo, pretty(grupo));
                    it.cat = 8;
                    for (Path vDir : list(gDir, true)) {
                        Var v = new Var();
                        v.file = nm(vDir);
                        v.label = pretty(v.file);
                        for (Path f : list(vDir, false)) {
                            if (nm(f).toLowerCase(Locale.ROOT).endsWith(".ogg")) v.files.add(f);
                        }
                        if (!v.files.isEmpty()) it.vars.add(v);
                    }
                    if (!it.vars.isEmpty()) items.add(it);
                }
            }
            sortItems();
        } catch (Exception ignored) {
        }
    }

    private void sortItems() {
        items.sort(Comparator.comparingInt((Item i) -> {
            int k = Arrays.asList(ORDER).indexOf(i.id);
            return k < 0 ? 99 : k;
        }).thenComparing(i -> i.nome.toLowerCase(Locale.ROOT)));
    }

    private boolean localized = false;

    /**
     * Usa os nomes do proprio jogo (no idioma dele) e esconde os itens que nao existem
     * nesta versao do Minecraft. Roda uma vez, quando o menu abre (o idioma ja esta carregado).
     */
    public void localize() {
        if (localized) return;
        try {
            if (!I18n.exists("item.minecraft.golden_apple")) return;
            localized = true;
            List<Item> keep = new ArrayList<>();
            for (Item it : items) {
                if (it.tipo.equals("item") || it.tipo.equals("block")) {
                    String ki = "item.minecraft." + it.id, kb = "block.minecraft." + it.id;
                    String nome = null;
                    if (it.tipo.equals("item") && I18n.exists(ki)) nome = I18n.get(ki);
                    else if (I18n.exists(kb)) nome = I18n.get(kb);
                    else if (I18n.exists(ki)) nome = I18n.get(ki);
                    if (nome == null) continue; // nao existe nesta versao
                    it.nome = nome;
                }
                keep.add(it);
            }
            items.clear();
            items.addAll(keep);
            sortItems();
        } catch (Throwable ignored) {
        }
    }

    private static int catOf(String tipo, String id) {
        if (tipo.equals("gui")) return 7;
        if (id.endsWith("_sword")) return 1;
        if (id.contains("apple") || id.contains("totem")) return 5;
        if (id.matches(".*(pickaxe|_axe|shovel|_hoe|shears|fishing_rod|flint_and_steel|^bow|crossbow|trident|mace|brush|on_a_stick|spyglass).*")) return 2;
        if (id.matches(".*(helmet|chestplate|leggings|boots|elytra|horse_armor|wolf_armor).*")) return 3;
        if (!id.contains("bucket") && !id.contains("seeds")
                && id.matches(".*(carrot|potato|bread|beef|porkchop|chicken|mutton|rabbit|cod|salmon|cookie|melon_slice|pumpkin_pie|cake|stew|soup|honey_bottle|beetroot|berries|dried_kelp|chorus_fruit|tropical_fish|pufferfish|rotten_flesh|spider_eye|steak).*")) return 4;
        return 6;
    }

    private static String pretty(String s) {
        String t = s.replace('_', ' ').replace('-', ' ').trim();
        if (t.isEmpty()) return s;
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    public Var findVar(String key, String file) {
        for (Item it : items) {
            if (!it.key().equals(key)) continue;
            for (Var v : it.vars) if (v.file.equals(file)) return v;
        }
        return null;
    }

    // ---------------------------------------------------------------- aplicar

    /** Guarda as escolhas e aplica no jogo no proximo tick. */
    public void requestApply(Map<String, String> novas) {
        choice.clear();
        choice.putAll(novas);
        save();
        applyPending = true;
    }

    public void tick(Minecraft mc) {
        if (!applyPending && !needFirstApply) return;
        if (mc.getOverlay() != null) return; // espera o jogo terminar de carregar
        applyPending = false;
        needFirstApply = false;
        try {
            apply(mc);
        } catch (Exception e) {
            System.err.println("[modtexturas] erro ao aplicar: " + e);
        }
    }

    private void apply(Minecraft mc) throws IOException {
        writePack();
        PackRepository repo = mc.getResourcePackRepository();
        repo.reload();
        String id = "file/" + PACK_DIR;
        List<String> sel = new ArrayList<>(repo.getSelectedIds());
        boolean changed = false;
        if (!sel.contains(id)) {
            sel.add(id);
            changed = true;
        } else if (!sel.get(sel.size() - 1).equals(id)) {
            sel.remove(id);
            sel.add(id); // no fim = prioridade maxima
            changed = true;
        }
        if (changed) {
            repo.setSelected(sel);
            mc.options.updateResourcePacks(repo); // salva e recarrega se mudou
        } else {
            mc.reloadResourcePacks();
        }
    }

    /** Caixas 18x18 dos slots do inventario (coordenadas de uma imagem 256x256). */
    private static final int[][] BOXES = buildBoxes();

    private static int[][] buildBoxes() {
        List<int[]> b = new ArrayList<>();
        int[][] fixo = {{7, 7}, {7, 25}, {7, 43}, {7, 61}, {76, 61}, {97, 17}, {115, 17}, {97, 35}, {115, 35}};
        for (int[] f : fixo) b.add(f);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) b.add(new int[]{7 + 18 * c, 83 + 18 * r});
        for (int c = 0; c < 9; c++) b.add(new int[]{7 + 18 * c, 141});
        return b.toArray(new int[0][]);
    }

    /** Tira as linhas (borda) dos slots pintando com a cor de fora. Devolve false se nao deu. */
    private boolean stripLines(Path src, Path dst) {
        try (InputStream in = Files.newInputStream(src)) {
            java.awt.image.BufferedImage raw = javax.imageio.ImageIO.read(in);
            if (raw == null) return false;
            int w = raw.getWidth(), h = raw.getHeight();
            java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) im.setRGB(x, y, raw.getRGB(x, y));
            int s = Math.max(1, w / 256);
            for (int[] bx : BOXES) {
                int x1 = bx[0] * s, y1 = bx[1] * s, x2 = (bx[0] + 18) * s - 1, y2 = (bx[1] + 18) * s - 1;
                for (int y = y1; y <= y2; y++) {
                    for (int x = x1; x <= x2; x++) {
                        boolean l = x - x1 < s, r = x2 - x < s, t = y - y1 < s, b = y2 - y < s;
                        if (!(l || r || t || b)) continue;
                        int sx = l ? x1 - 2 * s : (r ? x2 + 2 * s : x);
                        int sy = t ? y1 - 2 * s : (b ? y2 + 2 * s : y);
                        sx = Math.max(0, Math.min(w - 1, sx));
                        sy = Math.max(0, Math.min(h - 1, sy));
                        im.setRGB(x, y, im.getRGB(sx, sy));
                    }
                }
            }
            return javax.imageio.ImageIO.write(im, "png", dst.toFile());
        } catch (Throwable t) {
            return false;
        }
    }

    private void writePack() throws IOException {
        Path dir = packDir();
        if (Files.exists(dir)) {
            try (Stream<Path> s = Files.walk(dir)) {
                List<Path> all = new ArrayList<>();
                s.forEach(all::add);
                all.sort(Comparator.reverseOrder());
                for (Path p : all) Files.deleteIfExists(p);
            }
        }
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("pack.mcmeta"),
                "{\"pack\":{\"pack_format\":" + Compat.PACK_FORMAT
                        + ",\"description\":\"Escolhas do Mod Texturas (gerado automaticamente)\"}}",
                StandardCharsets.UTF_8);
        for (Map.Entry<String, String> e : choice.entrySet()) {
            Var v = findVar(e.getKey(), e.getValue());
            if (v == null) continue;
            String[] kv = e.getKey().split("/", 2);
            if (kv[0].equals("som")) {
                String sd = SOUND_DIR.get(kv[1]);
                if (sd == null) continue;
                Path out = dir.resolve("assets").resolve("minecraft").resolve("sounds").resolve(sd);
                Files.createDirectories(out);
                for (Path f : v.files) Files.copy(f, out.resolve(nm(f)), StandardCopyOption.REPLACE_EXISTING);
                continue;
            }
            if (kv[0].equals("gui")) {
                Path gd = dir.resolve("assets").resolve("minecraft").resolve("textures").resolve("gui").resolve("container");
                Files.createDirectories(gd);
                Path dst = gd.resolve("inventory.png");
                if (invLines) Files.copy(v.src, dst, StandardCopyOption.REPLACE_EXISTING);
                else if (v.alt != null) Files.copy(v.alt, dst, StandardCopyOption.REPLACE_EXISTING);
                else if (!stripLines(v.src, dst)) Files.copy(v.src, dst, StandardCopyOption.REPLACE_EXISTING);
                continue;
            }
            Path out = dir.resolve("assets").resolve("minecraft").resolve("textures").resolve(kv[0]);
            Files.createDirectories(out);
            Files.copy(v.src, out.resolve(kv[1] + ".png"), StandardCopyOption.REPLACE_EXISTING);
            if (v.mcmeta != null) Files.copy(v.mcmeta, out.resolve(kv[1] + ".png.mcmeta"), StandardCopyOption.REPLACE_EXISTING);
            if (e.getKey().equals("item/enchanted_golden_apple")) {
                // o modelo da maca encantada usa a textura da maca normal; aqui ele passa a usar a propria
                Path md = dir.resolve("assets").resolve("minecraft").resolve("models").resolve("item");
                Files.createDirectories(md);
                Files.writeString(md.resolve("enchanted_golden_apple.json"),
                        "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"minecraft:item/enchanted_golden_apple\"}}",
                        StandardCharsets.UTF_8);
            }
        }
    }
}
