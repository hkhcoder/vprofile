package com.visualpathit.account.service;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.visualpathit.account.model.Image;
import com.visualpathit.account.repository.ImageRepository;

/**
 * Checks, shrinks and stores uploaded pictures in MySQL.
 *
 * <p>Only JPEG, PNG, GIF and WebP are accepted, recognised by their first bytes rather
 * than the file name. Large JPEG and PNG pictures are scaled down so the database stays
 * small; GIF and WebP are stored as they are.</p>
 */
@Service
public class ImageService {

    public static final long MAX_UPLOAD_BYTES = 5L * 1024 * 1024;

    /** How the picture will be used decides its maximum size. */
    public enum Kind {
        POST(1600, false), AVATAR(400, true), COVER(1600, false);

        private final int maxSide;
        private final boolean square;

        Kind(final int maxSide, final boolean square) {
            this.maxSide = maxSide;
            this.square = square;
        }
    }

    private static final Logger LOG = LoggerFactory.getLogger(ImageService.class);
    private static final long MAX_PIXELS = 40_000_000L;
    private static final float JPEG_QUALITY = 0.85f;

    @Autowired
    private ImageRepository imageRepository;

    /** Thrown for files that are not acceptable pictures; the message is shown to the user. */
    public static class InvalidImageException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public InvalidImageException(final String message) {
            super(message);
        }
    }

    /** Validates and stores the upload. Returns the new image id, or null if no file was chosen. */
    @Transactional
    public Long store(final MultipartFile file, final Long ownerId, final Kind kind) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_UPLOAD_BYTES) {
            throw new InvalidImageException("That picture is too big. The limit is 5 MB.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new InvalidImageException("Could not read the uploaded file.");
        }
        return store(bytes, ownerId, kind);
    }

    @Transactional
    public Long store(final byte[] bytes, final Long ownerId, final Kind kind) {
        String type = detectType(bytes);
        if (type == null) {
            throw new InvalidImageException("Please choose a JPEG, PNG, GIF or WebP picture.");
        }
        Image image = new Image();
        image.setOwnerId(ownerId);
        image.setContentType(type);
        image.setData(bytes);
        if ("image/jpeg".equals(type) || "image/png".equals(type)) {
            shrink(bytes, type, kind, image);
        }
        return imageRepository.save(image).getId();
    }

    @Transactional
    public void delete(final long id) {
        imageRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Image find(final long id) {
        return imageRepository.findById(id).orElse(null);
    }

    /** Recognises the picture format from its first bytes ("magic numbers"). */
    public static String detectType(final byte[] b) {
        if (b == null || b.length < 12) {
            return null;
        }
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        if (b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8') {
            return "image/gif";
        }
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        return null;
    }

    /**
     * Scales the picture down to the size limit of its kind (and crops avatars square).
     * Decoding uses subsampling, so even a 24-megapixel photo needs only a few MB of heap.
     */
    private void shrink(final byte[] bytes, final String type, final Kind kind, final Image image) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                if ((long) w * h > MAX_PIXELS) {
                    throw new InvalidImageException("That picture has too many pixels.");
                }
                image.setWidth(w);
                image.setHeight(h);
                boolean needsCrop = kind.square && w != h;
                if (Math.max(w, h) <= kind.maxSide && !needsCrop) {
                    return;
                }
                ImageReadParam param = reader.getDefaultReadParam();
                int step = Math.max(1, Math.min(w, h) / (kind.maxSide * 2));
                param.setSourceSubsampling(step, step, 0, 0);
                BufferedImage src = reader.read(0, param);
                BufferedImage out = resize(src, kind, "image/png".equals(type));
                byte[] encoded = encode(out, type);
                if (needsCrop || encoded.length < bytes.length) {
                    image.setData(encoded);
                    image.setWidth(out.getWidth());
                    image.setHeight(out.getHeight());
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof InvalidImageException ie) {
                throw ie;
            }
            LOG.debug("Keeping original image, resize failed: {}", e.toString());
        }
    }

    private static BufferedImage resize(final BufferedImage src, final Kind kind, final boolean keepAlpha) {
        int sx = 0;
        int sy = 0;
        int sw = src.getWidth();
        int sh = src.getHeight();
        if (kind.square) {
            int side = Math.min(sw, sh);
            sx = (sw - side) / 2;
            sy = (sh - side) / 2;
            sw = side;
            sh = side;
        }
        double scale = Math.min(1.0, (double) kind.maxSide / Math.max(sw, sh));
        int tw = Math.max(1, (int) Math.round(sw * scale));
        int th = Math.max(1, (int) Math.round(sh * scale));
        BufferedImage out = new BufferedImage(tw, th, keepAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, tw, th, sx, sy, sx + sw, sy + sh, null);
        g.dispose();
        return out;
    }

    private static byte[] encode(final BufferedImage img, final String type) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        if ("image/png".equals(type)) {
            ImageIO.write(img, "png", bos);
            return bos.toByteArray();
        }
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (ImageOutputStream out = ImageIO.createImageOutputStream(bos)) {
            writer.setOutput(out);
            ImageWriteParam p = writer.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality(JPEG_QUALITY);
            writer.write(null, new IIOImage(img, null, null), p);
        } finally {
            writer.dispose();
        }
        return bos.toByteArray();
    }
}
