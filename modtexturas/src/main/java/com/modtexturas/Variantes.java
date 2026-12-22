package com.modtexturas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Le as texturas que vem dentro do mod, guarda o que o jogador escolheu e gera o resource pack
 * "ModTexturas-Escolhas" (na pasta resourcepacks) com as imagens escolhidas.
 *
 * Onde colocar as imagens no mod:
 *   assets/modtexturas/textures/variantes/item/golden_apple/azul.png
 *   assets/modtexturas/textures/variantes/block/stone/rachada.png
 * (pasta "item" ou "block", depois o nome da textura do Minecraft, depois uma imagem por opcao)
 */
public final class Variantes {
    public static final Variantes I = new Variantes();

    public static final String PACK_DIR = "ModTexturas-Escolhas";

    public static final class Var {
        public String file;      // nome do arquivo sem .png
        public String label;     // nome bonito
        public int w = 16, h = 16;
        public String texPath;   // caminho da textura dentro do mod (pra desenhar no menu)
        public Path src;
    }

    public static final class Item {
        public String tipo;      // item ou block
        public String id;        // golden_apple
        public String nome;      // Maçã dourada
        public List<Var> vars = new ArrayList<>();

        public String key() {
            return tipo + "/" + id;
        }
    }

    public final List<Item> items = new ArrayList<>();
    /** O que esta aplicado agora: "item/golden_apple" -> "azul". Sem entrada = textura original. */
    public final Map<String, String> choice = new LinkedHashMap<>();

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
                    for (Map.Entry<String, com.google.gson.JsonElement> e : o.getAsJsonObject("escolhas").entrySet()) {
                        if (findVar(e.getKey(), e.getValue().getAsString()) != null) {
                            choice.put(e.getKey(), e.getValue().getAsString());
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        // se ha escolhas mas o pack sumiu (ou e a primeira vez), gera e liga quando o jogo terminar de carregar
        if (!choice.isEmpty() && !Files.isDirectory(packDir())) needFirstApply = true;
    }

    private void save() {
        try {
            JsonObject o = new JsonObject();
            JsonObject esc = new JsonObject();
            for (Map.Entry<String, String> e : choice.entrySet()) esc.addProperty(e.getKey(), e.getValue());
            o.add("escolhas", esc);
            Files.createDirectories(cfgFile().getParent());
            Files.writeString(cfgFile(), gson.toJson(o), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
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
                    for (Map.Entry<String, com.google.gson.JsonElement> e : o.entrySet()) {
                        nomes.put(e.getKey(), e.getValue().getAsString());
                    }
                }
            }
            var rp = mod.get().findPath("assets/modtexturas/textures/variantes");
            if (rp.isEmpty()) return;
            Path root = rp.get();
            for (String tipo : new String[]{"item", "block"}) {
                Path tdir = root.resolve(tipo);
                if (!Files.isDirectory(tdir)) continue;
                List<Path> ids = new ArrayList<>();
                try (Stream<Path> s = Files.list(tdir)) {
                    s.filter(Files::isDirectory).forEach(ids::add);
                }
                for (Path idDir : ids) {
                    String id = idDir.getFileName().toString().replace("/", "");
                    Item it = new Item();
                    it.tipo = tipo;
                    it.id = id;
                    it.nome = nomes.getOrDefault(id, pretty(id));
                    List<Path> pngs = new ArrayList<>();
                    try (Stream<Path> s = Files.list(idDir)) {
                        s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")).forEach(pngs::add);
                    }
                    pngs.sort(Comparator.comparing(p -> p.getFileName().toString()));
                    for (Path png : pngs) {
                        String fn = png.getFileName().toString();
                        fn = fn.substring(0, fn.length() - 4);
                        if (fn.endsWith("/")) fn = fn.substring(0, fn.length() - 1);
                        Var v = new Var();
                        v.file = fn;
                        v.label = pretty(fn);
                        v.src = png;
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
                        it.vars.add(v);
                    }
                    if (!it.vars.isEmpty()) items.add(it);
                }
            }
            Collections.sort(items, Comparator.comparing((Item i) -> i.nome.toLowerCase(Locale.ROOT)));
        } catch (Exception ignored) {
        }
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
            Path out = dir.resolve("assets").resolve("minecraft").resolve("textures").resolve(kv[0]);
            Files.createDirectories(out);
            Files.copy(v.src, out.resolve(kv[1] + ".png"), StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
