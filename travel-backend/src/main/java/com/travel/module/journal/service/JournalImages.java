package com.travel.module.journal.service;

import com.travel.common.exception.BusinessException;
import com.travel.module.journal.dto.Journal.Image;
import com.travel.module.journal.dto.Journal.Attachment;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Iterator;

@Component
public class JournalImages {


    // 不信任扩展名或浏览器 MIME。先检查尺寸，再降采样，避免解码超大原图。
    Attachment prepare(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > 3L * 1024 * 1024) {
            throw new BusinessException(400, "每张照片须小于或等于 3 MB，且不能为空");
        }
        try (var stream = file.getInputStream(); var input = new MemoryCacheImageInputStream(stream)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalid();
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String mime = switch (reader.getFormatName().toUpperCase(java.util.Locale.ROOT)) {
                    case "JPEG" -> "image/jpeg";
                    case "PNG" -> "image/png";
                    default -> throw invalid();
                };
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width < 1 || height < 1 || width > 12000 || height > 12000
                        || (long) width * height > 50_000_000) {
                    throw new BusinessException(400, "照片尺寸过大，请缩小后再上传");
                }
                int sample = Math.max(1, Math.max(width, height) / 640);
                var params = reader.getDefaultReadParam();
                params.setSourceSubsampling(sample, sample, 0, 0);
                BufferedImage scaled = reader.read(0, params);
                return new Attachment(new Image(mime, file.getBytes()), thumbnail(scaled));
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException ex) {
            throw invalid();
        }
    }

    private static byte[] thumbnail(BufferedImage source) throws IOException {
        double scale = Math.min(1d, 480d / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) (source.getWidth() * scale));
        int height = Math.max(1, (int) (source.getHeight() * scale));
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, width, height, Color.WHITE, null);
        } finally {
            g.dispose();
        }
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(out, "jpeg", bytes);
        return bytes.toByteArray();
    }

    private static BusinessException invalid() {
        return new BusinessException(400, "请上传有效的 JPEG 或 PNG 照片");
    }
}
