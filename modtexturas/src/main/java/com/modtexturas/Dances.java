package com.modtexturas;

/**
 * 50 dancas: cada uma combina um padrao de bracos, de pernas e de corpo no ritmo (bpm) da musica de fundo.
 * As musicas sao originais (feitas pro mod), no estilo de cada ritmo.
 */
public final class Dances {
    private Dances() {
    }

    /** Nome do arquivo de som e batidas por minuto. */
    public static final String[] STYLE = {"funk", "forro", "samba", "axe", "brega", "pagode", "carimbo", "frevo", "sertanejo", "capoeira", "eletro", "chip", "trap", "reggae", "techno", "disco", "polka", "salsa", "pop", "bhangra", "swing", "euro", "hiphop", "reggaeton", "folk"};
    public static final int[] BPM = {130, 120, 100, 125, 130, 95, 118, 140, 100, 90, 128, 150, 140, 80, 150, 120, 130, 100, 120, 110, 150, 135, 90, 95, 140};

    // nome, estilo, bracos, pernas, corpo, rapido(0/1)
    private static final Object[][] D = {
            {"Samba no pé", 2, 3, 7, 1, 0}, {"Samba de roda", 2, 2, 7, 4, 0}, {"Pagode de mesa", 5, 5, 7, 1, 0}, {"Pagodeiro", 5, 2, 7, 5, 0},
            {"Forró pé de serra", 1, 5, 2, 1, 0}, {"Xote colado", 1, 5, 0, 1, 0}, {"Baião", 1, 5, 1, 2, 0}, {"Arrasta-pé", 1, 0, 2, 1, 0},
            {"Quadrilha junina", 1, 9, 1, 3, 0}, {"Frevo (sombrinha)", 7, 0, 5, 3, 0}, {"Maracatu", 9, 9, 1, 2, 0}, {"Carimbó", 6, 9, 7, 4, 0},
            {"Lambada", 3, 3, 7, 3, 0}, {"Axé: Dança da garrafa", 3, 11, 3, 1, 0}, {"Axé: Quebradeira", 3, 4, 2, 3, 0}, {"Capoeira: Ginga", 9, 4, 7, 2, 0},
            {"Capoeira: Meia-lua", 9, 6, 5, 2, 0}, {"Dança do Créu", 0, 11, 6, 3, 1}, {"Passinho malandro", 0, 3, 2, 1, 0}, {"Passinho do bailão", 0, 1, 2, 3, 0},
            {"Funk: Deboche", 0, 2, 7, 3, 0}, {"Funk: Tamborzão", 0, 7, 3, 2, 0}, {"Brega funk: Quebra", 4, 3, 6, 3, 0}, {"Brega funk: Perna bamba", 4, 6, 2, 1, 0},
            {"Tecnobrega", 4, 0, 1, 1, 0}, {"Sertanejo: Dancinha", 8, 5, 1, 1, 0}, {"Sertanejo: Chapéu", 8, 8, 2, 5, 0}, {"Vaneirão", 8, 9, 1, 3, 0},
            {"Reggae suave", 13, 3, 7, 1, 0}, {"Dança do ventilador", 10, 9, 0, 4, 1}, {"Dança do pinguim", 11, 6, 2, 1, 0}, {"Dança da galinha", 10, 6, 3, 5, 0},
            {"Dança do gato", 11, 1, 3, 1, 0}, {"Dança do siri", 11, 7, 2, 1, 0}, {"Dança do tchu tcha", 0, 4, 2, 3, 0}, {"Dança da vassoura", 10, 5, 7, 3, 0},
            {"Dança do helicóptero", 14, 6, 0, 4, 1}, {"Dança do foguete", 14, 10, 0, 2, 0}, {"Dança da cobra", 10, 3, 7, 3, 0}, {"Dança do sapo", 11, 11, 3, 2, 0},
            {"Dança do palhaço", 11, 7, 5, 1, 0}, {"Eletro: Mãos pro alto", 10, 0, 0, 1, 0}, {"Eletro: Pulinho", 10, 1, 0, 5, 1}, {"Techno: Cabeçada", 14, 8, 0, 5, 1},
            {"Techno: Pogo", 14, 4, 0, 2, 1}, {"Trap: Swag", 12, 2, 7, 3, 0}, {"Trap: Ombro", 12, 3, 2, 1, 0}, {"Phonk: Drift", 12, 11, 3, 2, 0},
            {"Chiptune: Pixel", 11, 1, 6, 5, 1}, {"Chiptune: Marcha", 11, 7, 1, 1, 0},
            {"Harlem Shake (meme)", 21, 6, 6, 7, 1},
            {"Cha-Cha Slide", 22, 1, 9, 1, 0},
            {"Running Man", 22, 4, 1, 2, 0},
            {"Carlton", 18, 3, 7, 1, 0},
            {"Nae Nae", 22, 15, 2, 3, 0},
            {"Whip", 22, 16, 2, 1, 0},
            {"Dougie", 22, 3, 9, 6, 0},
            {"Griddy", 22, 4, 6, 3, 0},
            {"Renegade (TikTok)", 18, 13, 2, 3, 0},
            {"Savage (TikTok)", 22, 13, 7, 6, 0},
            {"K-pop: Ponto", 18, 10, 2, 1, 0},
            {"K-pop: Coreografia", 18, 9, 1, 5, 0},
            {"Bollywood", 19, 9, 1, 3, 0},
            {"Bhangra", 19, 0, 5, 1, 0},
            {"YMCA", 15, 14, 0, 0, 0},
            {"Disco Fever", 15, 13, 7, 6, 0},
            {"Cotton Eye Joe", 24, 7, 5, 1, 0},
            {"Polca", 16, 5, 1, 1, 0},
            {"Cossack (agachadinho)", 24, 6, 8, 0, 0},
            {"Dança irlandesa", 24, 7, 5, 0, 1},
            {"Salsa", 17, 3, 7, 6, 0},
            {"Bachata", 17, 5, 2, 6, 0},
            {"Merengue", 17, 1, 1, 1, 0},
            {"Swing", 20, 9, 1, 3, 0},
            {"Lindy hop", 20, 4, 5, 1, 1},
            {"Flamenco", 17, 10, 6, 3, 0},
            {"Reggaeton", 23, 2, 7, 6, 0},
            {"Dembow", 23, 3, 3, 6, 0},
            {"Eurodance", 21, 0, 1, 5, 0},
            {"Raise the Roof", 21, 15, 0, 5, 0},
            {"Sprinkler", 22, 12, 2, 1, 0},
            {"Cabbage Patch", 18, 9, 0, 1, 0},
            {"Cupid Shuffle", 22, 5, 9, 1, 0},
            {"Passinho do Jamal", 0, 18, 2, 1, 0},
            {"Dab Alternado (do vídeo)", 22, 17, 3, 6, 0},
            {"Dab Rápido (do vídeo)", 22, 17, 1, 5, 1},
            {"Diabinho (mão no rosto)", 22, 0, 0, 0, 0}
    };

    public static final int COUNT = D.length;

    /** Trecho da musica (segundos) que toca nessa danca com o Mod Musica; null = a musica toda. */
    public static float[] segment(int i) {
        return null;
    }

    /** Danca com som proprio do usuario: {bpm, segundo da 1a batida}; o arquivo .ogg tem "jamal" no nome. */
    public static float[] special(int i) {
        if ("Passinho do Jamal".equals(D[i][0])) return new float[]{80f, 0.27f};
        return null;
    }

    public static final String DEVIL = "Diabinho (mão no rosto)";
    /** Dura\u00e7\u00e3o do ciclo da dan\u00e7a do diabinho (s). */
    private static final float DT = 5.2f;

    public static boolean silent(int i) {
        return DEVIL.equals(D[i][0]);
    }

    private static float sm(float a, float b, float x) {
        float t = Math.max(0f, Math.min(1f, (x - a) / (b - a)));
        return t * t * (3f - 2f * t);
    }

    /** true enquanto o rostinho de diabo aparece (depois de levar a mao ao rosto e virar). */
    public static boolean devilFace(float s) {
        float c = s % DT;
        return c >= 1.35f && c < 3.9f;
    }

    /** Mao vai ao rosto, vira a cabeca, o diabinho aparece, depois volta. */
    private static void devil(float s, float[] p) {
        float c = s % DT;
        float up = sm(0f, .55f, c) - sm(4.0f, 4.7f, c);
        float turn = sm(.6f, 1.3f, c) - sm(3.9f, 4.6f, c);
        float laugh = devilFace(s) ? (float) Math.sin((c - 1.35f) * 22.0) : 0f;
        p[5] = -1.95f * up;
        p[6] = -.45f * up;
        p[7] = .1f * up;
        p[1] = .55f * turn;
        p[3] = .3f * turn;
        p[0] = -.12f * turn + .05f * laugh;
        p[8] = .05f * (float) Math.sin(s * 2.0);
        p[10] = -.12f;
        p[4] = .05f * turn;
        p[15] = Math.max(0f, laugh) * .006f;
    }

    public static int indexOf(String n) {
        for (int i = 0; i < D.length; i++) if (n.equals(D[i][0])) return i;
        return 0;
    }

    public static String name(int i) {
        return (String) D[i][0];
    }

    public static int style(int i) {
        return (Integer) D[i][1];
    }

    private static float sn(double v) {
        return (float) Math.sin(v);
    }

    private static float pos(double v) {
        return (float) Math.max(0, v);
    }

    /** Mesmo vetor de Emotes.pose (0 cabeca XYZ, 3 corpo Y, 4 corpo X, 5-7 braco D, 8-10 braco E, 11-14 pernas, 15 pulo). */
    public static void pose(int i, float s, float[] p) {
        pose(i, s, p, 0f, 0f);
    }

    /** bpm > 0: segue a batida de uma musica (s = posicao da musica, off = segundo da 1a batida). */
    public static void pose(int i, float s, float[] p, float bpm, float off) {
        if (DEVIL.equals(D[i][0])) {
            devil(s, p);
            return;
        }
        Object[] d = D[i];
        int st = (Integer) d[1], arm = (Integer) d[2], leg = (Integer) d[3], body = (Integer) d[4];
        double rate = bpm > 0 ? bpm : BPM[st];
        double ph = (s - (bpm > 0 ? off : 0)) * rate / 60.0 * Math.PI * 2.0 * ((Integer) d[5] == 1 && bpm <= 0 ? 2 : 1);
        float u = sn(ph), v = sn(ph + Math.PI), q = sn(ph * 2), h = sn(ph * 0.5);
        switch (arm) {
            case 0 -> {
                p[5] = -2.8f + .25f * u;
                p[8] = -2.8f + .25f * v;
                p[7] = .35f;
                p[10] = -.35f;
            }
            case 1 -> {
                p[5] = -.5f - 1.4f * pos(u);
                p[8] = -.5f - 1.4f * pos(-u);
                p[7] = .2f;
                p[10] = -.2f;
            }
            case 2 -> {
                p[5] = -.2f;
                p[6] = .6f;
                p[7] = .9f + .1f * u;
                p[8] = -.2f;
                p[9] = -.6f;
                p[10] = -.9f - .1f * u;
            }
            case 3 -> {
                p[5] = -1.5f + .9f * u;
                p[8] = -1.5f + .9f * sn(ph + Math.PI / 2);
                p[7] = .4f;
                p[10] = -.4f;
            }
            case 4 -> {
                p[5] = -1.4f - .8f * pos(q);
                p[8] = -1.4f - .8f * pos(-q);
                p[6] = -.4f;
                p[9] = .4f;
            }
            case 5 -> {
                p[5] = -1.1f + .1f * u;
                p[6] = -.6f;
                p[8] = -1.1f - .1f * u;
                p[9] = .6f;
            }
            case 6 -> {
                p[7] = 1.4f + .3f * q;
                p[10] = -1.4f - .3f * q;
            }
            case 7 -> {
                p[5] = -.6f + .3f * q;
                p[8] = -.6f + .3f * q;
                p[7] = .2f;
                p[10] = -.2f;
            }
            case 8 -> {
                p[5] = -2.7f;
                p[6] = -.9f + .15f * u;
                p[8] = -2.7f;
                p[9] = .9f - .15f * u;
            }
            case 9 -> {
                p[5] = -1.5f + .9f * u;
                p[6] = .9f * (float) Math.cos(ph) - .3f;
                p[8] = -1.5f + .9f * v;
                p[9] = .9f * (float) Math.cos(ph + Math.PI) + .3f;
            }
            case 10 -> {
                p[5] = -.4f - 2.6f * pos(h);
                p[8] = -.4f - 2.6f * pos(-h);
                p[7] = .2f;
                p[10] = -.2f;
            }
            case 12 -> {
                p[5] = -1.55f + .2f * q;
                p[8] = -2.7f;
                p[9] = .9f;
            }
            case 13 -> {
                p[5] = -.2f - 2.5f * pos(h);
                p[7] = .5f * pos(h);
                p[8] = -.2f - 2.5f * pos(-h);
                p[10] = -.5f * pos(-h);
            }
            case 14 -> {
                int k = ((int) Math.floor(ph / (Math.PI * 2))) & 3;
                if (k == 0) {
                    p[5] = -3.0f;
                    p[7] = .6f;
                    p[8] = -3.0f;
                    p[10] = -.6f;
                } else if (k == 1) {
                    p[5] = -2.4f;
                    p[6] = -1.1f;
                    p[8] = -2.4f;
                    p[9] = 1.1f;
                } else if (k == 2) {
                    p[5] = -2.2f;
                    p[6] = -.8f;
                    p[8] = -.5f;
                } else {
                    p[5] = -3.1f;
                    p[7] = -.1f;
                    p[8] = -3.1f;
                    p[10] = .1f;
                }
            }
            case 15 -> {
                p[5] = -2.0f - .7f * q;
                p[8] = -2.0f - .7f * q;
                p[7] = .1f;
                p[10] = -.1f;
            }
            case 17 -> {
                // braco sobre o rosto (dab), um de cada vez, cabeca baixa inclinando
                float r = pos(u), l = pos(-u);
                p[5] = -.2f - 2.0f * r;
                p[6] = .9f * r;
                p[7] = -.3f * r;
                p[8] = -.2f - 2.0f * l;
                p[9] = -.9f * l;
                p[10] = .3f * l;
                p[0] = .35f;
                p[2] = .3f * u;
                p[1] = -.25f * u;
            }
            case 18 -> {
                // passinho do video: bracos cruzados no peito, depois um braco sobe na diagonal
                double c = (ph / (Math.PI * 2)) % 8.0;
                if (c < 0) c += 8.0;
                float r = pos(h), l = pos(-h);
                p[5] = -1.2f - .3f * r;
                p[6] = .9f;
                p[8] = -1.2f - .3f * l;
                p[9] = -.9f;
                if (c >= 4 && c < 6) {
                    p[5] = -2.9f;
                    p[6] = -.4f;
                } else if (c >= 6) {
                    p[8] = -2.9f;
                    p[9] = .4f;
                }
                p[0] = .1f;
                p[2] = .15f * h;
            }
            case 16 -> {
                p[5] = -2.0f + .9f * q;
                p[6] = -.5f;
                p[8] = -.2f;
            }
            default -> {
                p[5] = .5f;
                p[8] = .5f;
                p[6] = -.2f;
                p[9] = .2f;
            }
        }
        switch (leg) {
            case 0 -> p[15] = Math.abs(u) * .05f;
            case 1 -> {
                p[11] = .8f * u;
                p[13] = -.8f * u;
                p[15] = Math.abs(u) * .03f;
            }
            case 2 -> {
                p[12] = pos(u) * .5f;
                p[14] = -pos(-u) * .5f;
                p[15] = Math.abs(q) * .03f;
            }
            case 3 -> {
                float bob = (1f - (float) Math.cos(ph * 2)) / 2f;
                p[11] = -bob * .9f;
                p[13] = -bob * .9f;
                p[4] += bob * .3f;
                p[15] = -bob * .3f;
            }
            case 4 -> {
                p[12] = .2f;
                p[14] = -.2f;
                p[15] = Math.abs(u) * .03f;
            }
            case 5 -> {
                p[11] = pos(u) * 1.2f;
                p[13] = pos(-u) * 1.2f;
                p[15] = Math.abs(u) * .03f;
            }
            case 6 -> {
                float w = sn(ph * 3);
                p[11] = w * .4f;
                p[13] = -w * .4f;
                p[12] = pos(w) * .2f;
                p[14] = -pos(-w) * .2f;
                p[15] = Math.abs(w) * .03f;
            }
            case 8 -> {
                p[11] = -1.4f * pos(u);
                p[13] = -1.4f * pos(-u);
                p[4] -= .1f;
                p[15] = -.25f;
            }
            case 9 -> {
                p[12] = u * .5f;
                p[14] = u * .5f;
                p[11] = .3f * q;
                p[15] = Math.abs(q) * .02f;
            }
            default -> {
                p[11] = u * .35f;
                p[13] = -u * .35f;
                p[12] = .15f + .1f * u;
                p[14] = -.15f + .1f * u;
                p[15] = Math.abs(u) * .025f;
            }
        }
        switch (body) {
            case 1 -> p[3] += .3f * u;
            case 2 -> p[4] += .15f + .2f * q;
            case 3 -> {
                p[3] += .6f * u;
                p[1] = -.4f * u;
            }
            case 4 -> p[3] += (float) (ph * .12);
            case 5 -> {
                p[0] += .25f * q;
                p[3] += .15f * u;
            }
            case 6 -> {
                p[3] += .4f * u;
                p[4] += .15f * (float) Math.cos(ph);
            }
            case 7 -> {
                p[1] = .5f * sn(ph * 4);
                p[3] += .2f * u;
            }
            default -> {
            }
        }
    }
}
