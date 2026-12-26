package com.modtexturas;

/**
 * 50 dancas: cada uma combina um padrao de bracos, de pernas e de corpo no ritmo (bpm) da musica de fundo.
 * As musicas sao originais (feitas pro mod), no estilo de cada ritmo.
 */
public final class Dances {
    private Dances() {
    }

    /** Nome do arquivo de som e batidas por minuto. */
    public static final String[] STYLE = {"funk", "forro", "samba", "axe", "brega", "pagode", "carimbo", "frevo", "sertanejo", "capoeira", "eletro", "chip", "trap", "reggae", "techno"};
    public static final int[] BPM = {130, 120, 100, 125, 130, 95, 118, 140, 100, 90, 128, 150, 140, 80, 150};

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
            {"Chiptune: Pixel", 11, 1, 6, 5, 1}, {"Chiptune: Marcha", 11, 7, 1, 1, 0}
    };

    public static final int COUNT = D.length;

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
        Object[] d = D[i];
        int st = (Integer) d[1], arm = (Integer) d[2], leg = (Integer) d[3], body = (Integer) d[4];
        double ph = s * BPM[st] / 60.0 * Math.PI * 2.0 * ((Integer) d[5] == 1 ? 2 : 1);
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
            default -> {
            }
        }
    }
}
