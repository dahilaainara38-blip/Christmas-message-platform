package com.christmaswish.platform.share;

import com.christmaswish.platform.wall.MessageWall;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class ShareImageRenderer {

    private static final Color PAPER = new Color(7, 26, 21);
    private static final Color PANEL = new Color(15, 48, 38);
    private static final Color INK = new Color(244, 238, 223);
    private static final Color MUTED = new Color(167, 185, 170);
    private static final Color ACCENT = new Color(216, 185, 120);
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm")
                    .withZone(ZoneId.of("Asia/Shanghai"));

    public byte[] render(String assetType, MessageWall wall, String shareUrl) {
        return switch (assetType) {
            case "QR_CODE" -> renderQr(shareUrl, 512);
            case "OG_IMAGE" -> renderOgImage(wall);
            case "SHARE_POSTER" -> renderPoster(wall, shareUrl);
            default -> throw new IllegalArgumentException("Unsupported share asset: " + assetType);
        };
    }

    private byte[] renderQr(String shareUrl, int size) {
        try {
            BitMatrix matrix = new MultiFormatWriter().encode(
                    shareUrl,
                    BarcodeFormat.QR_CODE,
                    size,
                    size,
                    Map.of(
                            EncodeHintType.CHARACTER_SET, "UTF-8",
                            EncodeHintType.MARGIN, 2,
                            EncodeHintType.ERROR_CORRECTION, "M"));
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            return output.toByteArray();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to generate QR code", exception);
        }
    }

    private byte[] renderOgImage(MessageWall wall) {
        BufferedImage image = new BufferedImage(1200, 630, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = graphics(image);
        graphics.setColor(PAPER);
        graphics.fillRect(0, 0, 1200, 630);

        BufferedImage tree = loadTreeImage();
        drawCover(graphics, tree, 720, 0, 480, 630, 0.62);
        graphics.setColor(new Color(7, 26, 21, 105));
        graphics.fillRect(720, 0, 480, 630);

        graphics.setColor(INK);
        graphics.setFont(new Font(Font.SERIF, Font.PLAIN, 58));
        drawWrapped(graphics, wall.getTitle(), 72, 180, 600, 74, 3);

        graphics.setColor(MUTED);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 26));
        drawWrapped(
                graphics,
                wall.getIntro() == null ? "一份值得等待的圣诞祝福" : wall.getIntro(),
                72,
                440,
                560,
                38,
                2);

        graphics.setColor(ACCENT);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        graphics.drawString("Christmas Wish", 72, 560);
        return png(image);
    }

    private byte[] renderPoster(MessageWall wall, String shareUrl) {
        BufferedImage image = new BufferedImage(1080, 1440, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = graphics(image);
        drawCover(graphics, loadTreeImage(), 0, 0, 1080, 1440, 0.62);
        graphics.setColor(new Color(7, 26, 21, 188));
        graphics.fillRect(0, 0, 1080, 1440);

        graphics.setColor(ACCENT);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        graphics.drawString("A GIFT WORTH WAITING FOR", 76, 110);

        graphics.setColor(INK);
        graphics.setFont(new Font(Font.SERIF, Font.PLAIN, 74));
        int titleBottom = drawWrapped(graphics, wall.getTitle(), 76, 220, 760, 90, 3);

        graphics.setColor(MUTED);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 30));
        int introBottom = drawWrapped(
                graphics,
                wall.getIntro() == null ? "愿你所有的期待，都在圣诞节如约而至。" : wall.getIntro(),
                76,
                titleBottom + 42,
                720,
                44,
                3);

        graphics.setColor(INK);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 28));
        graphics.drawString(
                DATE_FORMAT.format(wall.getUnlockAt()) + " 解锁",
                76,
                introBottom + 58);

        int qrSize = 300;
        int qrX = 704;
        int qrY = 1080;
        graphics.setColor(new Color(244, 238, 223));
        graphics.fill(new RoundRectangle2D.Double(qrX - 20, qrY - 20, qrSize + 40, qrSize + 40, 28, 28));
        graphics.drawImage(
                bytesToImage(renderQr(shareUrl, qrSize)),
                qrX,
                qrY,
                qrSize,
                qrSize,
                null);

        graphics.setColor(INK);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 24));
        graphics.drawString("扫码打开这棵圣诞树", 76, 1220);
        graphics.setColor(ACCENT);
        graphics.setFont(new Font(Font.SERIF, Font.PLAIN, 34));
        graphics.drawString("Christmas Wish", 76, 1340);
        return png(image);
    }

    private Graphics2D graphics(BufferedImage image) {
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        return graphics;
    }

    private void drawCover(
            Graphics2D graphics,
            BufferedImage image,
            int x,
            int y,
            int width,
            int height,
            double brightness) {
        double scale = Math.max(
                (double) width / image.getWidth(),
                (double) height / image.getHeight());
        int drawWidth = (int) Math.ceil(image.getWidth() * scale);
        int drawHeight = (int) Math.ceil(image.getHeight() * scale);
        int drawX = x + (width - drawWidth) / 2;
        int drawY = y + (height - drawHeight) / 2;
        graphics.setComposite(
                java.awt.AlphaComposite.getInstance(
                        java.awt.AlphaComposite.SRC_OVER,
                        (float) brightness));
        graphics.drawImage(image, drawX, drawY, drawWidth, drawHeight, null);
        graphics.setComposite(java.awt.AlphaComposite.SrcOver);
    }

    private int drawWrapped(
            Graphics2D graphics,
            String text,
            int x,
            int y,
            int maxWidth,
            int lineHeight,
            int maxLines) {
        FontMetrics metrics = graphics.getFontMetrics();
        StringBuilder line = new StringBuilder();
        int lineIndex = 0;
        int baseline = y;
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            String candidate = line.toString() + character;
            if (metrics.stringWidth(candidate) > maxWidth && !line.isEmpty()) {
                graphics.drawString(line.toString(), x, baseline);
                line.setLength(0);
                lineIndex++;
                baseline += lineHeight;
                if (lineIndex >= maxLines) {
                    return baseline;
                }
            }
            line.append(character);
        }
        if (!line.isEmpty() && lineIndex < maxLines) {
            graphics.drawString(line.toString(), x, baseline);
            baseline += lineHeight;
        }
        return baseline;
    }

    private BufferedImage loadTreeImage() {
        try (InputStream input = new ClassPathResource("share/tree-concept.png").getInputStream()) {
            BufferedImage image = ImageIO.read(input);
            if (image == null) {
                throw new IllegalStateException("Share tree image cannot be decoded");
            }
            return image;
        } catch (IOException exception) {
            throw new IllegalStateException("Share tree image is unavailable", exception);
        }
    }

    private BufferedImage bytesToImage(byte[] bytes) {
        try {
            return ImageIO.read(new java.io.ByteArrayInputStream(bytes));
        } catch (IOException exception) {
            throw new IllegalStateException("Generated QR cannot be decoded", exception);
        }
    }

    private byte[] png(BufferedImage image) {
        try {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to encode share image", exception);
        }
    }
}

