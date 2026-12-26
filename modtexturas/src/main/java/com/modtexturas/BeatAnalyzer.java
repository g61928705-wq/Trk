package com.modtexturas;

import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Descobre o BPM e onde cai a primeira batida de uma musica .ogg (analisa ate 60 s, numa thread). */
final class BeatAnalyzer {
    private BeatAnalyzer() {
    }

    /** {bpm, segundoDaPrimeiraBatida}; NaN no bpm = nao deu pra analisar. */
    private static final Map<Path, float[]> RESULT = new HashMap<>();
    private static final Set<Path> BUSY = new HashSet<>();

    static synchronized float[] get(Path p) {
        if (p == null) return null;
        float[] r = RESULT.get(p);
        if (r != null) return r;
        if (BUSY.add(p)) {
            Thread t = new Thread(() -> {
                float[] res;
                try {
                    res = analyze(p);
                } catch (Throwable e) {
                    res = new float[]{Float.NaN, 0f};
                }
                synchronized (BeatAnalyzer.class) {
                    RESULT.put(p, res);
                    BUSY.remove(p);
                }
            }, "trk-batida");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        }
        return null;
    }

    private static float[] analyze(Path path) throws Exception {
        byte[] raw = Files.readAllBytes(path);
        if (raw.length < 4 || raw[0] != 'O' || raw[1] != 'g' || raw[2] != 'g' || raw[3] != 'S') return new float[]{Float.NaN, 0f};
        ByteBuffer mem = MemoryUtil.memAlloc(raw.length);
        mem.put(raw).flip();
        long h = 0;
        try (MemoryStack st = MemoryStack.stackPush()) {
            IntBuffer err = st.mallocInt(1);
            h = STBVorbis.stb_vorbis_open_memory(mem, err, null);
            if (h == 0) return new float[]{Float.NaN, 0f};
            STBVorbisInfo info = STBVorbisInfo.malloc(st);
            STBVorbis.stb_vorbis_get_info(h, info);
            int ch = info.channels(), sr = info.sample_rate();
            int hop = sr / 100; // 100 quadros de energia por segundo
            int maxFrames = 6000; // 60 s
            float[] env = new float[maxFrames];
            ShortBuffer buf = MemoryUtil.memAllocShort(hop * ch);
            int n = 0;
            try {
                while (n < maxFrames) {
                    int got = STBVorbis.stb_vorbis_get_samples_short_interleaved(h, ch, buf);
                    if (got <= 0) break;
                    double e = 0;
                    for (int i = 0; i < got * ch; i++) {
                        float v = buf.get(i) / 32768f;
                        e += v * v;
                    }
                    env[n++] = (float) Math.sqrt(e / Math.max(1, got * ch));
                    if (got < hop) {
                        // quadro curto: continua lendo
                    }
                }
            } finally {
                MemoryUtil.memFree(buf);
            }
            if (n < 800) return new float[]{Float.NaN, 0f};
            // fluxo de onset: aumento de energia
            float[] fl = new float[n];
            for (int i = 1; i < n; i++) fl[i] = Math.max(0f, env[i] - env[i - 1]);
            // tira a media local
            float[] f2 = new float[n];
            for (int i = 0; i < n; i++) {
                int a = Math.max(0, i - 20), b = Math.min(n, i + 20);
                float m = 0;
                for (int k = a; k < b; k++) m += fl[k];
                f2[i] = Math.max(0f, fl[i] - m / (b - a) * 1.2f);
            }
            double best = -1;
            int bestLag = 0;
            for (int lag = 33; lag <= 86; lag++) { // 70..180 bpm
                double s = 0;
                for (int i = lag; i < n; i++) s += f2[i] * f2[i - lag];
                for (int i = 2 * lag; i < n; i += 1) s += .5 * f2[i] * f2[i - 2 * lag];
                s /= (n - lag);
                double bpm = 6000.0 / lag;
                double w = 1.0 - Math.abs(Math.log(bpm / 115.0)) * .25; // prefere 90..140
                s *= w;
                if (s > best) {
                    best = s;
                    bestLag = lag;
                }
            }
            if (bestLag == 0) return new float[]{Float.NaN, 0f};
            // refina o periodo com meio quadro: testa lag +-0.5
            double bpm = 6000.0 / bestLag;
            // fase: onde as batidas caem melhor
            int bo = 0;
            double bs = -1;
            for (int o = 0; o < bestLag; o++) {
                double s = 0;
                for (int i = o; i < n; i += bestLag) s += f2[i];
                if (s > bs) {
                    bs = s;
                    bo = o;
                }
            }
            return new float[]{(float) bpm, bo / 100f};
        } finally {
            if (h != 0) STBVorbis.stb_vorbis_close(h);
            MemoryUtil.memFree(mem);
        }
    }
}
