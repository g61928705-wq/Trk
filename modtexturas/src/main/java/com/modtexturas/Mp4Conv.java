package com.modtexturas;

import org.jcodec.api.SequenceEncoder;
import org.jcodec.codecs.mjpeg.JpegDecoder;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.model.Picture;
import org.jcodec.common.model.Rational;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

/** Converte a gravacao (AVI com quadros JPEG) pra MP4/H.264, que a galeria do celular abre. Usa o jcodec (BSD). */
final class Mp4Conv {
    private Mp4Conv() {
    }

    /** Devolve o MP4 criado ou null se falhou (nesse caso o AVI continua valendo). */
    static Path convert(Path avi, int w, int h, int fps) {
        Path mp4 = avi.resolveSibling(avi.getFileName().toString().replaceAll("\\.avi$", "") + ".mp4");
        File out = mp4.toFile();
        try {
            byte[] d = Files.readAllBytes(avi);
            ByteBuffer b = ByteBuffer.wrap(d).order(ByteOrder.LITTLE_ENDIAN);
            SequenceEncoder enc = SequenceEncoder.createWithFps(NIOUtils.writableChannel(out), Rational.R(fps, 1));
            enc.configureCodec(java.util.Collections.singletonMap("h264", "rc:cqp,qp:30,keyInterval:1"));
            JpegDecoder dec = new JpegDecoder();
            int pl = ((w + 15) & ~15) * ((h + 15) & ~15);
            int pos = 12, n = 0;
            while (pos + 8 <= d.length) {
                String id = new String(d, pos, 4, "ISO-8859-1");
                int len = b.getInt(pos + 4);
                if (len < 0 || pos + 8 + len > d.length) break;
                if (id.equals("LIST")) {
                    pos += 12;
                    continue;
                }
                if (id.equals("idx1")) break;
                if (id.equals("00dc")) {
                    byte[][] planes = new byte[][]{new byte[pl], new byte[pl], new byte[pl]};
                    Picture p = dec.decodeFrame(ByteBuffer.wrap(d, pos + 8, len), planes);
                    enc.encodeNativeFrame(Picture.createPicture(p.getWidth(), p.getHeight(), planes, p.getColor()));
                    n++;
                }
                pos += 8 + len + (len & 1);
            }
            enc.finish();
            if (n == 0) throw new IllegalStateException("sem quadros");
            return mp4;
        } catch (Throwable t) {
            try {
                Files.deleteIfExists(mp4);
            } catch (Throwable ignored) {
            }
            return null;
        }
    }
}
