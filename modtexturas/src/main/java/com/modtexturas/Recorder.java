package com.modtexturas;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.stb.STBIWriteCallback;
import org.lwjgl.system.MemoryUtil;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Gravador de tela (sem audio). Salva um video AVI (MJPEG) que abre no celular e no PC.
 * Os quadros sao comprimidos numa thread separada pra segurar o FPS.
 */
public final class Recorder {
    public static final Recorder I = new Recorder();
    public static final String[] FPS_N = {"10", "15", "20", "30"};
    private static final int[] FPS_V = {10, 15, 20, 30};
    public static final String[] SCALE_N = {"50%", "75%", "100%"};
    private static final float[] SCALE_V = {0.5f, 0.75f, 1f};
    public static final String[] Q_N = {"Baixa (arquivo pequeno)", "Média", "Alta"};
    private static final int[] Q_V = {55, 75, 90};

    /** Recebe pixels RGBA (um int por pixel) e o tamanho. */
    public interface Sink {
        void accept(int[] px, int w, int h);
    }

    private static final class Frame {
        final int[] px;
        final int w, h;

        Frame(int[] px, int w, int h) {
            this.px = px;
            this.w = w;
            this.h = h;
        }
    }

    private volatile boolean active;
    private long nextAt;
    private long startedAt;
    private int outW, outH, fps, quality;
    private float scale;
    private BlockingQueue<Frame> queue;
    private Thread worker;
    private volatile boolean stopFlag;
    private Path outFile;
    private volatile int written;
    private volatile int dropped;
    public volatile String lastInfo = "";
    private boolean capturing;
    private long hudSec = -1;
    private String hudTxt;

    public boolean active() {
        return active;
    }

    public long seconds() {
        return active ? (System.currentTimeMillis() - startedAt) / 1000 : 0;
    }

    private static Path baseDir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("trkgravacoes");
    }

    public void start(Minecraft mc) {
        if (active) return;
        Util U = Util.I;
        fps = FPS_V[Math.min(U.b("recFps"), FPS_V.length - 1)];
        scale = SCALE_V[Math.min(U.b("recScale"), SCALE_V.length - 1)];
        quality = Q_V[Math.min(U.b("recQ"), Q_V.length - 1)];
        int w = Math.max(16, (int) (mc.getWindow().getWidth() * scale)) & ~15;
        int h = Math.max(16, (int) (mc.getWindow().getHeight() * scale)) & ~15;
        outW = w;
        outH = h;
        try {
            Files.createDirectories(baseDir());
            outFile = baseDir().resolve("gravacao-" + new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date()) + ".avi");
        } catch (IOException e) {
            say(mc, "Não consegui criar a pasta de gravações.", ChatFormatting.RED);
            Util.I.box.put("recOn", 0);
            return;
        }
        queue = new ArrayBlockingQueue<>(6);
        stopFlag = false;
        written = 0;
        dropped = 0;
        startedAt = System.currentTimeMillis();
        nextAt = 0;
        active = true;
        final Path f = outFile;
        final int fw = outW, fh = outH, ffps = fps, fq = quality;
        final BlockingQueue<Frame> q = queue;
        worker = new Thread(() -> work(f, fw, fh, ffps, fq, q), "trk-gravador");
        worker.setPriority(Thread.MIN_PRIORITY + 1);
        worker.setDaemon(true);
        worker.start();
        say(mc, "Gravando... (F8 ou o menu para parar)", ChatFormatting.RED);
    }

    public void stop(Minecraft mc) {
        if (!active) return;
        active = false;
        stopFlag = true;
        final Thread w = worker;
        final Path f = outFile;
        final int fw = outW, fh = outH, ffps = fps;
        new Thread(() -> {
            try {
                if (w != null) w.join(20000);
            } catch (InterruptedException ignored) {
            }
            Path fin = f;
            Minecraft.getInstance().execute(() -> say(Minecraft.getInstance(), "Gravação parada. Convertendo pra MP4, aguarde...", ChatFormatting.YELLOW));
            Path mp4 = Mp4Conv.convert(f, fw, fh, ffps);
            if (mp4 != null) {
                fin = mp4;
                try {
                    Files.deleteIfExists(f);
                } catch (Throwable ignored) {
                }
            }
            String msg = "Gravação salva: " + fin + (mp4 == null ? " (não deu pra converter pra MP4, ficou em AVI)" : "");
            if (Util.I.b("recDl") == 1) {
                Path dl = copyOut(fin);
                if (dl != null) msg += "  (cópia: " + dl + ")";
                Path gl = copyToGallery(fin);
                if (gl != null) msg += "  | Galeria: " + gl;
            }
            lastInfo = msg;
            final String m = msg;
            Minecraft.getInstance().execute(() -> say(Minecraft.getInstance(), m, ChatFormatting.GREEN));
        }, "trk-gravador-fim").start();
    }

    /** Copia pro armazenamento do celular (Download) pra voce achar no seu app de arquivos/galeria. */
    private static Path copyOut(Path f) {
        String[] cand = {"/storage/emulated/0/Download/TrkGravacoes", "/sdcard/Download/TrkGravacoes",
                System.getProperty("user.home", "") + "/Downloads/TrkGravacoes"};
        for (String c : cand) {
            try {
                if ((c.startsWith("/storage") || c.startsWith("/sdcard")) && !Files.isDirectory(Paths.get("/storage/emulated/0")) && !Files.isDirectory(Paths.get("/sdcard"))) continue;
                Path d = Paths.get(c);
                Files.createDirectories(d);
                Path t = d.resolve(f.getFileName().toString());
                Files.copy(f, t, StandardCopyOption.REPLACE_EXISTING);
                return t;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /** No celular: copia pra Movies (galeria) e pede pro Android escanear, melhor esforco. */
    private static Path copyToGallery(Path f) {
        try {
            if (!Files.isDirectory(Paths.get("/storage/emulated/0")) && !Files.isDirectory(Paths.get("/sdcard"))) return null;
            String root = Files.isDirectory(Paths.get("/storage/emulated/0")) ? "/storage/emulated/0" : "/sdcard";
            Path d = Paths.get(root, "Movies", "TrkGravacoes");
            Files.createDirectories(d);
            Path t = d.resolve(f.getFileName().toString());
            Files.copy(f, t, StandardCopyOption.REPLACE_EXISTING);
            final String ts = t.toString();
            new Thread(() -> {
                String[][] cmds = {
                        {"am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file://" + ts},
                        {"/system/bin/am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file://" + ts}};
                for (String[] c : cmds) {
                    try {
                        Process p = new ProcessBuilder(c).redirectErrorStream(true).start();
                        if (!p.waitFor(6, java.util.concurrent.TimeUnit.SECONDS)) p.destroyForcibly();
                        else if (p.exitValue() == 0) return;
                    } catch (Throwable ignored) {
                    }
                }
            }, "trk-scan").start();
            return t;
        } catch (Throwable e) {
            return null;
        }
    }

    private static void say(Minecraft mc, String s, ChatFormatting c) {
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(s).withStyle(c), false);
    }

    /** Chamado todo quadro (no HUD). */
    public void frame(Minecraft mc) {
        if (!active || capturing || mc.level == null) return;
        long now = System.nanoTime();
        if (now < nextAt) return;
        nextAt = now + 1_000_000_000L / fps;
        capturing = true;
        try {
            Compat.capture((px, w, h) -> {
                capturing = false;
                if (!active) return;
                if (!queue.offer(new Frame(px, w, h))) dropped++;
            });
        } catch (Throwable t) {
            capturing = false;
            active = false;
            stopFlag = true;
            say(mc, "A gravação parou: essa versão não deixou capturar a tela.", ChatFormatting.RED);
            Util.I.box.put("recOn", 0);
        }
    }

    /** Liga/desliga conforme a opcao do menu. */
    public void tick(Minecraft mc) {
        boolean want = Util.I.b("recOn") == 1;
        if (want && !active) start(mc);
        else if (!want && active) stop(mc);
        if (active && mc.level == null) {
            Util.I.box.put("recOn", 0);
            stop(mc);
        }
    }

    public void drawHud(net.minecraft.client.gui.GuiGraphics g, Minecraft mc) {
        if (!active || Util.I.b("recHud") != 1) return;
        long s = seconds();
        if (s != hudSec || hudTxt == null) {
            hudSec = s;
            hudTxt = "REC " + (s / 60 < 10 ? "0" : "") + (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
        }
        String t = hudTxt;
        boolean blink = (System.currentTimeMillis() / 600) % 2 == 0;
        int x = mc.getWindow().getGuiScaledWidth() - 60;
        if (blink) g.fill(x, 6, x + 6, 12, 0xFFFF2020);
        g.drawString(mc.font, t, x + 9, 5, 0xFFFFFFFF);
    }

    // ---------------------------------------------------------------- thread de compressao + AVI

    private static void work(Path file, int w, int h, int fps, int q, BlockingQueue<Frame> queue) {
        List<int[]> index = new ArrayList<>(); // offset, tamanho
        long maxFrame = 0;
        ByteBuffer rgb = MemoryUtil.memAlloc(w * h * 3);
        ByteArrayOutputStream buf = new ByteArrayOutputStream(w * h / 4);
        STBIWriteCallback cb = STBIWriteCallback.create((ctx, data, size) -> {
            ByteBuffer d = STBIWriteCallback.getData(data, size);
            byte[] arr = new byte[size];
            d.get(arr);
            buf.write(arr, 0, size);
        });
        try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "rw")) {
            raf.setLength(0);
            raf.write(new byte[HDR]); // cabecalho (preenchido no fim)
            long moviStart = HDR;
            int frames = 0;
            long pos = moviStart;
            int[] xs = null;
            int lw = -1, lh = -1;
            while (true) {
                Frame fr = queue.poll(200, java.util.concurrent.TimeUnit.MILLISECONDS);
                if (fr == null) {
                    if (I.stopFlag) break;
                    continue;
                }
                if (fr.w != lw || fr.h != lh) {
                    lw = fr.w;
                    lh = fr.h;
                    xs = new int[w];
                    for (int x = 0; x < w; x++) xs[x] = Math.min(lw - 1, (int) ((long) x * lw / w));
                }
                int o = 0;
                for (int y = 0; y < h; y++) {
                    int sy = Math.min(lh - 1, (int) ((long) y * lh / h));
                    int row = sy * lw;
                    for (int x = 0; x < w; x++) {
                        int v = fr.px[row + xs[x]];
                        rgb.put(o++, (byte) (v & 255));
                        rgb.put(o++, (byte) ((v >> 8) & 255));
                        rgb.put(o++, (byte) ((v >> 16) & 255));
                    }
                }
                buf.reset();
                STBImageWrite.stbi_write_jpg_to_func(cb, 0L, w, h, 3, rgb, q);
                byte[] jpg = buf.toByteArray();
                int len = jpg.length;
                int pad = len & 1;
                ByteBuffer ch = ByteBuffer.allocate(8 + len + pad).order(ByteOrder.LITTLE_ENDIAN);
                ch.put((byte) '0').put((byte) '0').put((byte) 'd').put((byte) 'c');
                ch.putInt(len);
                ch.put(jpg);
                if (pad == 1) ch.put((byte) 0);
                raf.write(ch.array());
                index.add(new int[]{(int) (pos - moviStart + 4), len});
                pos += 8 + len + pad;
                maxFrame = Math.max(maxFrame, len);
                frames++;
                I.written = frames;
            }
            // indice
            ByteBuffer idx = ByteBuffer.allocate(8 + 16 * index.size()).order(ByteOrder.LITTLE_ENDIAN);
            idx.put(new byte[]{'i', 'd', 'x', '1'});
            idx.putInt(16 * index.size());
            for (int[] e : index) {
                idx.put(new byte[]{'0', '0', 'd', 'c'});
                idx.putInt(0x10);
                idx.putInt(e[0]);
                idx.putInt(e[1]);
            }
            raf.write(idx.array());
            long total = raf.length();
            // cabecalho
            raf.seek(0);
            raf.write(header(w, h, fps, frames, (int) maxFrame, (int) (pos - moviStart), (int) (total - 8)));
        } catch (Throwable t) {
            I.lastInfo = "Erro ao gravar: " + t;
        } finally {
            cb.free();
            MemoryUtil.memFree(rgb);
        }
    }

    private static final int HDR = 12 + 12 + 8 + 56 + 12 + 8 + 56 + 8 + 40 + 12; // ate o inicio de 'movi' dados

    private static byte[] header(int w, int h, int fps, int frames, int maxFrame, int moviData, int riffSize) {
        ByteBuffer b = ByteBuffer.allocate(HDR).order(ByteOrder.LITTLE_ENDIAN);
        fcc(b, "RIFF");
        b.putInt(riffSize);
        fcc(b, "AVI ");
        fcc(b, "LIST");
        b.putInt(4 + 8 + 56 + 12 + 8 + 56 + 8 + 40);
        fcc(b, "hdrl");
        fcc(b, "avih");
        b.putInt(56);
        b.putInt(1_000_000 / fps);
        b.putInt(maxFrame * fps);
        b.putInt(0);
        b.putInt(0x10);
        b.putInt(frames);
        b.putInt(0);
        b.putInt(1);
        b.putInt(maxFrame);
        b.putInt(w);
        b.putInt(h);
        b.putInt(0).putInt(0).putInt(0).putInt(0);
        fcc(b, "LIST");
        b.putInt(4 + 8 + 56 + 8 + 40);
        fcc(b, "strl");
        fcc(b, "strh");
        b.putInt(56);
        fcc(b, "vids");
        fcc(b, "MJPG");
        b.putInt(0);
        b.putShort((short) 0).putShort((short) 0);
        b.putInt(0);
        b.putInt(1);
        b.putInt(fps);
        b.putInt(0);
        b.putInt(frames);
        b.putInt(maxFrame);
        b.putInt(-1);
        b.putInt(0);
        b.putShort((short) 0).putShort((short) 0).putShort((short) w).putShort((short) h);
        fcc(b, "strf");
        b.putInt(40);
        b.putInt(40);
        b.putInt(w);
        b.putInt(h);
        b.putShort((short) 1).putShort((short) 24);
        fcc(b, "MJPG");
        b.putInt(w * h * 3);
        b.putInt(0).putInt(0).putInt(0).putInt(0);
        fcc(b, "LIST");
        b.putInt(4 + moviData);
        fcc(b, "movi");
        return b.array();
    }

    private static void fcc(ByteBuffer b, String s) {
        for (int i = 0; i < 4; i++) b.put((byte) s.charAt(i));
    }

    /** Lista as gravacoes salvas (mais novas primeiro). */
    public List<File> list() {
        File[] fs = baseDir().toFile().listFiles((d, n) -> n.endsWith(".avi") || n.endsWith(".mp4"));
        List<File> l = new ArrayList<>();
        if (fs != null) {
            java.util.Arrays.sort(fs, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            for (File f : fs) l.add(f);
        }
        return l;
    }

    public String dirText() {
        return baseDir().toString();
    }

    public String copyToDownloads(File f) {
        Path p = copyOut(f.toPath());
        return p == null ? null : p.toString();
    }
}
