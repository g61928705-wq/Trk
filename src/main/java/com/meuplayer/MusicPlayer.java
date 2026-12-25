package com.meuplayer;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTThreadLocalContext;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Stream;

/** Toca arquivos .ogg usando o OpenAL que o proprio Minecraft ja iniciou. */
public class MusicPlayer {
    public static final MusicPlayer INSTANCE = new MusicPlayer();

    private final List<Path> tracks = new ArrayList<>();
    private final Random random = new Random();
    private Path folder;
    private List<Path> queue = new ArrayList<>();
    private int qIndex = -1;
    private Path currentPath = null;
    private int source = 0;
    private int buffer = 0;
    private boolean paused = false;
    private boolean loading = false;
    private boolean shuffle = false;
    private boolean repeat = false;
    private float volume = 0.7f;
    private float lengthSec = 0f;
    private volatile int loadToken = 0;
    private String error = "";

    // ---------- pasta / lista ----------

    public void setFolder(Path f) {
        folder = f;
        try {
            Files.createDirectories(f);
        } catch (IOException ignored) {
        }
    }

    public Path getFolder() {
        return folder;
    }

    private List<Path> bundledCache = null;
    private List<Path> exclusiveCache = null; // musicas exclusivas de playlists (nao aparecem em "Todas") // o conteudo do .jar nao muda: lista so uma vez

    public void refresh() {
        tracks.clear();
        // 1) musicas que vem DENTRO do mod (.jar)
        java.util.Set<String> seen = new java.util.HashSet<>();
        if (bundledCache == null) {
            List<Path> found = new ArrayList<>();
            try {
                java.util.Optional<Path> bundled = net.fabricmc.loader.api.FabricLoader.getInstance()
                        .getModContainer("meuplayer")
                        .flatMap(c -> c.findPath("assets/meuplayer/musicas"));
                if (bundled.isPresent()) {
                    try (Stream<Path> s = Files.list(bundled.get())) {
                        s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ogg"))
                                .forEach(found::add);
                    }
                }
                bundledCache = found;
            } catch (Exception e) {
                error = String.valueOf(e.getMessage());
            }
        }
        if (exclusiveCache == null) {
            List<Path> found = new ArrayList<>();
            try {
                java.util.Optional<Path> ex = net.fabricmc.loader.api.FabricLoader.getInstance()
                        .getModContainer("meuplayer")
                        .flatMap(c -> c.findPath("assets/meuplayer/triste"));
                if (ex.isPresent()) {
                    try (Stream<Path> s = Files.list(ex.get())) {
                        s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ogg"))
                                .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                                .forEach(found::add);
                    }
                }
                exclusiveCache = found;
            } catch (Exception e) {
                error = String.valueOf(e.getMessage());
            }
        }
        if (bundledCache != null) {
            for (Path p : bundledCache) if (seen.add(p.getFileName().toString())) tracks.add(p);
        }
        // 2) musicas soltas na pasta .minecraft/musicas
        if (folder != null) {
            try (Stream<Path> s = Files.list(folder)) {
                s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ogg"))
                        .forEach(p -> {
                            if (seen.add(p.getFileName().toString())) tracks.add(p);
                        });
            } catch (IOException e) {
                error = String.valueOf(e.getMessage());
            }
        }
        tracks.sort(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)));
    }

    /** Musicas que so existem dentro de uma playlist especifica (nao entram em "Todas as musicas"). */
    public List<Path> getExclusiveTracks() {
        return exclusiveCache == null ? new ArrayList<>() : exclusiveCache;
    }

    public List<Path> getTracks() {
        return tracks;
    }

    // ---------- controles ----------

    /** Define a fila (ex: uma playlist) e toca a musica de indice idx dela. */
    public void playQueue(List<Path> q, int idx) {
        if (q.isEmpty()) return;
        queue = new ArrayList<>(q);
        play(Math.max(0, Math.min(idx, queue.size() - 1)));
    }

    /** Uma unica thread decodifica as musicas, uma de cada vez (antes cada clique criava uma thread nova). */
    private static final java.util.concurrent.ExecutorService DECODER = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "meuplayer-decode");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });

    private void play(int qi) {
        if (qi < 0 || qi >= queue.size()) return;
        stopInternal();
        qIndex = qi;
        currentPath = queue.get(qi);
        paused = false;
        loading = true;
        error = "";
        final int token = ++loadToken;
        final Path path = currentPath;
        DECODER.execute(() -> {
            if (token == loadToken) decode(path, token); // clique repetido em "proxima": pula o que ja ficou velho
        });
    }

    public void togglePause() {
        if (source == 0) return;
        begin();
        try {
            if (paused) {
                AL10.alSourcePlay(source);
            } else {
                AL10.alSourcePause(source);
            }
            paused = !paused;
        } finally {
            end();
        }
    }

    public void next() {
        if (queue.isEmpty()) queue = new ArrayList<>(tracks);
        if (queue.isEmpty()) return;
        int i;
        if (shuffle && queue.size() > 1) {
            do {
                i = random.nextInt(queue.size());
            } while (i == qIndex);
        } else {
            i = (qIndex + 1) % queue.size();
        }
        play(i);
    }

    public void previous() {
        if (queue.isEmpty()) queue = new ArrayList<>(tracks);
        if (queue.isEmpty()) return;
        if (qIndex < 0) {
            play(0);
        } else if (getPositionSeconds() > 3f) {
            play(qIndex);
        } else {
            play((qIndex - 1 + queue.size()) % queue.size());
        }
    }

    public void seek(float seconds) {
        if (source != 0 && lengthSec > 0f) {
            begin();
            try {
                AL10.alSourcef(source, org.lwjgl.openal.AL11.AL_SEC_OFFSET, Math.max(0f, Math.min(seconds, lengthSec - 0.1f)));
            } finally {
                end();
            }
        }
    }

    public void setVolume(float v) {
        volume = Math.max(0f, Math.min(1f, v));
        applyGain();
    }

    public float getVolume() {
        return volume;
    }

    public boolean isShuffle() {
        return shuffle;
    }

    public void setShuffle(boolean b) {
        shuffle = b;
    }

    public boolean isRepeat() {
        return repeat;
    }

    public void setRepeat(boolean b) {
        repeat = b;
    }

    public boolean isPaused() {
        return paused;
    }

    public boolean isLoading() {
        return loading;
    }

    public boolean isActive() {
        return source != 0;
    }

    public Path getCurrentPath() {
        return currentPath;
    }

    public String getError() {
        return error;
    }

    public float getLengthSeconds() {
        return lengthSec;
    }

    public float getPositionSeconds() {
        if (source == 0) return 0f;
        begin();
        try {
            return AL10.alGetSourcef(source, org.lwjgl.openal.AL11.AL_SEC_OFFSET);
        } finally {
            end();
        }
    }

    /** Chamado todo tick: passa pra proxima musica quando a atual termina. */
    private long sleepAt = 0;
    private int sleepMin = 0;

    public void setSleepMinutes(int m) {
        sleepMin = m;
        sleepAt = m <= 0 ? 0 : System.currentTimeMillis() + m * 60_000L;
    }

    public int getSleepMinutes() {
        return sleepAt > 0 ? sleepMin : 0;
    }

    public long getSleepLeftMs() {
        return sleepAt <= 0 ? 0 : Math.max(0, sleepAt - System.currentTimeMillis());
    }

    /**
     * O Minecraft usa o volume geral do jogo como ganho do "ouvinte" do OpenAL, e isso
     * abaixava a musica junto. Aqui o ganho da musica compensa esse valor, entao o volume
     * do mod fica independente do volume do jogo.
     */
    private long playStartMs = 0;
    private long lastStatMs = 0;
    private long statAccMs = 0;
    private boolean autoDone = false;

    /** Toca de novo a ultima musica ouvida (guardada na configuracao). */
    public boolean playLast() {
        String n = Config.INSTANCE.lastSong;
        if (n == null || n.isEmpty()) return false;
        refresh();
        for (List<Path> src : List.of(new ArrayList<>(tracks), new ArrayList<>(getExclusiveTracks()))) {
            for (int i = 0; i < src.size(); i++) {
                if (src.get(i).getFileName().toString().equals(n)) {
                    playQueue(src, i);
                    return true;
                }
            }
        }
        return false;
    }

    /** Toca uma musica qualquer de "Todas as musicas". */
    public void playRandom() {
        refresh();
        if (tracks.isEmpty()) return;
        List<Path> all = new ArrayList<>(tracks);
        playQueue(all, random.nextInt(all.size()));
    }

    private void applyGain() {
        if (source == 0) return;
        begin();
        try {
            float lg = altActive ? 1f : AL10.alGetListenerf(AL10.AL_GAIN);
            float fade = Math.max(0.05f, Math.min(1f, (System.currentTimeMillis() - playStartMs) / 1500f));
            float vv = volume * fade;
            float t = lg > 0.001f ? vv / lg : vv;
            t = Math.max(0f, Math.min(t, 8f));
            AL10.alSourcef(source, AL10.AL_MAX_GAIN, Math.max(1f, t));
            AL10.alSourcef(source, AL10.AL_GAIN, t);
            AL10.alGetError(); // limpa qualquer erro (ex.: limite de ganho do driver)
        } catch (Throwable ignored) {
        } finally {
            end();
        }
    }

    private long sleepAt = 0L;

    /** Timer pra dormir: off, 15, 30, 60, 90 minutos. Quando acaba, pausa a musica. */
    public void cycleSleep() {
        int[] opt = {0, 15, 30, 60, 90};
        int cur = sleepMinutesLeft();
        int next = 0;
        if (cur > 0) {
            int idx = 0;
            for (int i = 1; i < opt.length; i++) if (cur <= opt[i]) { idx = i; break; }
            if (cur > 90) idx = opt.length - 1;
            next = opt[(idx + 1) % opt.length];
        } else {
            next = opt[1];
        }
        sleepAt = next == 0 ? 0L : System.currentTimeMillis() + next * 60000L;
    }

    public int sleepMinutesLeft() {
        return sleepAt == 0L ? 0 : (int) Math.max(1, (sleepAt - System.currentTimeMillis() + 59999L) / 60000L);
    }

    public void tick() {
        if (sleepAt != 0L && System.currentTimeMillis() >= sleepAt) {
            sleepAt = 0L;
            if (isActive() && !isPaused()) togglePause();
        }
        if (!autoDone) {
            Minecraft mc0 = Minecraft.getInstance();
            if (mc0.level != null) {
                autoDone = true;
                if (Config.INSTANCE.autoplay && source == 0 && !loading) playRandom();
            }
        }
        // estatisticas de uso: conta o tempo em que a musica esta tocando
        long nowMs = System.currentTimeMillis();
        if (source != 0 && !paused && !loading) {
            if (lastStatMs > 0) statAccMs += Math.min(nowMs - lastStatMs, 250);
            if (statAccMs >= 1000) {
                Config.INSTANCE.listenSec += statAccMs / 1000;
                statAccMs %= 1000;
                if (Config.INSTANCE.listenSec % 180 == 0) Config.INSTANCE.save();
            }
        }
        lastStatMs = nowMs;
        if (source != 0 && !loading) applyGain();
        if (sleepAt > 0 && System.currentTimeMillis() >= sleepAt) {
            sleepAt = 0;
            if (source != 0 && !paused) togglePause();
        }
        if (source == 0 || paused || loading) return;
        boolean stopped;
        begin();
        try {
            stopped = AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) == AL10.AL_STOPPED;
        } finally {
            end();
        }
        if (stopped) {
            if (repeat) {
                play(qIndex);
            } else {
                next();
            }
        }
    }

    // ---------- internos ----------

    private void stopInternal() {
        begin();
        try {
            if (source != 0) {
                AL10.alSourceStop(source);
                AL10.alDeleteSources(source);
                source = 0;
            }
            if (buffer != 0) {
                AL10.alDeleteBuffers(buffer);
                buffer = 0;
            }
        } finally {
            end();
        }
        lengthSec = 0f;
    }

    // ---------- contexto de audio proprio ----------
    // A musica toca num contexto OpenAL separado do jogo. Assim o volume-mestre do
    // Minecraft (que age no "ouvinte" do contexto do jogo) nao muda nem silencia a musica.

    private int depth = 0;
    private long altCtx = 0, altDev = 0;
    private boolean altOk = true;
    private boolean altActive = false;
    private boolean srcInAlt = false;

    private void begin() {
        if (depth++ > 0) return;
        altActive = false;
        if (!altOk) return;
        try {
            boolean want = source != 0 ? srcInAlt : Config.INSTANCE.indep;
            if (!want) return;
            long cur = ALC10.alcGetCurrentContext();
            long dev = ALC10.alcGetContextsDevice(cur);
            if (dev == 0) return;
            if (altCtx != 0 && dev != altDev) {
                // o jogo recriou o sistema de som: o que era nosso deixou de existir
                altCtx = 0;
                source = 0;
                buffer = 0;
                lengthSec = 0f;
                paused = false;
                srcInAlt = false;
            }
            if (altCtx == 0) {
                if (!ALC.createCapabilities(dev).ALC_EXT_thread_local_context) {
                    altOk = false;
                    return;
                }
                long c = ALC10.alcCreateContext(dev, (IntBuffer) null);
                if (c == 0) {
                    altOk = false;
                    return;
                }
                altCtx = c;
                altDev = dev;
            }
            if (EXTThreadLocalContext.alcSetThreadContext(altCtx)) {
                altActive = true;
            } else {
                altOk = false;
            }
        } catch (Throwable t) {
            altOk = false;
            altActive = false;
        }
    }

    private void end() {
        if (--depth > 0) return;
        if (altActive) {
            try {
                EXTThreadLocalContext.alcSetThreadContext(0L);
            } catch (Throwable ignored) {
            }
            altActive = false;
        }
    }

    private void decode(Path path, int token) {
        ByteBuffer file = null;
        ShortBuffer pcm = null;
        int channels = 0;
        int rate = 0;
        int frames = 0;
        String failure = null;
        try {
            try (java.nio.channels.FileChannel ch = java.nio.channels.FileChannel.open(path)) {
                long size = ch.size();
                if (size <= 0 || size > Integer.MAX_VALUE) throw new IOException("Arquivo de tamanho invalido");
                file = MemoryUtil.memAlloc((int) size);
                while (file.hasRemaining()) {
                    if (ch.read(file) < 0) break;
                }
                file.flip();
            }
            if (token != loadToken) throw new IOException("cancelado");
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer err = stack.mallocInt(1);
                long vorbis = STBVorbis.stb_vorbis_open_memory(file, err, null);
                if (vorbis == 0L) {
                    throw new IOException("Arquivo OGG invalido (erro " + err.get(0) + ")");
                }
                try {
                    STBVorbisInfo info = STBVorbisInfo.malloc(stack);
                    STBVorbis.stb_vorbis_get_info(vorbis, info);
                    channels = info.channels();
                    rate = info.sample_rate();
                    if (channels > 2) throw new IOException("So suporto mono ou estereo");
                    int total = STBVorbis.stb_vorbis_stream_length_in_samples(vorbis);
                    pcm = MemoryUtil.memAllocShort(total * channels);
                    frames = STBVorbis.stb_vorbis_get_samples_short_interleaved(vorbis, channels, pcm);
                    pcm.limit(frames * channels);
                } finally {
                    STBVorbis.stb_vorbis_close(vorbis);
                }
            }
        } catch (Throwable t) {
            failure = t.getMessage() == null ? t.toString() : t.getMessage();
            if (pcm != null) {
                MemoryUtil.memFree(pcm);
                pcm = null;
            }
        } finally {
            if (file != null) MemoryUtil.memFree(file);
        }

        final ShortBuffer outPcm = pcm;
        final int outChannels = channels;
        final int outRate = rate;
        final int outFrames = frames;
        final String outFailure = failure;
        Minecraft.getInstance().execute(() -> {
            if (outFailure != null || outPcm == null) {
                if (outPcm != null) MemoryUtil.memFree(outPcm);
                if (token == loadToken) {
                    loading = false;
                    error = outFailure == null ? "Falha ao carregar" : outFailure;
                }
                return;
            }
            startPlayback(outPcm, outChannels, outRate, outFrames, token);
        });
    }

    private void startPlayback(ShortBuffer pcm, int channels, int rate, int frames, int token) {
        if (token != loadToken) {
            MemoryUtil.memFree(pcm);
            return;
        }
        begin();
        try {
            srcInAlt = altActive;
            playStartMs = System.currentTimeMillis();
            Config.INSTANCE.plays++;
            if (currentPath != null) {
                Config.INSTANCE.lastSong = currentPath.getFileName().toString();
                if (Config.INSTANCE.toast) {
                    try {
                        String nm = Config.INSTANCE.lastSong;
                        if (nm.toLowerCase(Locale.ROOT).endsWith(".ogg")) nm = nm.substring(0, nm.length() - 4);
                        Minecraft.getInstance().gui.setOverlayMessage(Component.literal("\u266A " + nm), false);
                    } catch (Throwable ignored) {
                    }
                }
            }
            buffer = AL10.alGenBuffers();
            AL10.alBufferData(buffer,
                    channels == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16,
                    pcm, rate);
            source = AL10.alGenSources();
            AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
            AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSource3f(source, AL10.AL_POSITION, 0f, 0f, 0f);
            applyGain();
            AL10.alSourcePlay(source);
            lengthSec = frames / (float) rate;
            loading = false;
        } catch (Throwable t) {
            error = String.valueOf(t.getMessage());
            loading = false;
            stopInternal();
        } finally {
            end();
            MemoryUtil.memFree(pcm);
        }
    }
}
