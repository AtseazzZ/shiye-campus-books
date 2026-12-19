package cn.shiye.books;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

/** Only accept small JPEGs. Check dimensions before decoding and discard metadata. */
final class Cover {
    private Cover() {}
    static byte[] read(String data) {
        if (data == null || data.isBlank()) return null;
        String prefix = "data:image/jpeg;base64,";
        if (!data.startsWith(prefix) || data.length() > 900_000)
            throw new Problem(400, "封面需为压缩后的 JPEG 图片，请重新选择。");
        var reader = ImageIO.getImageReadersByFormatName("jpeg").next();
        try (var in = new MemoryCacheImageInputStream(new ByteArrayInputStream(
                Base64.getDecoder().decode(data.substring(prefix.length()))))) {
            reader.setInput(in);
            if (reader.getWidth(0) > 1200 || reader.getHeight(0) > 1200)
                throw new Problem(400, "封面长宽不能超过 1200 像素。");
            BufferedImage image = reader.read(0);
            var out = new ByteArrayOutputStream();
            if (ImageIO.write(image, "jpeg", out)) return out.toByteArray();
        } catch (IOException | IllegalArgumentException e) {
            throw new Problem(400, "无法读取这张封面，请更换图片。");
        } finally {
            reader.dispose();
        }
        throw new Problem(400, "不支持的封面格式。");
    }
}
