package com.zaobian.order.image;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.zaobian.order.common.ApiException;

@Service
public class ImageStorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int MAX_INPUT_EDGE = 12_000;
    private static final int MAX_OUTPUT_EDGE = 960;
    private static final Pattern MANAGED_IMAGE =
            Pattern.compile("^/media/menu/[0-9a-fA-F-]{36}\\.jpg$");

    private final Path menuDirectory;

    public ImageStorageService(
            @Value("${app.image.root:../img}") String imageRoot
    ) throws IOException {
        Path root = Path.of(imageRoot).toAbsolutePath().normalize();
        this.menuDirectory = root.resolve("menu");
        Files.createDirectories(menuDirectory);
    }

    public String storeMenuImage(MultipartFile file) {
        validateUpload(file);

        BufferedImage source;
        try {
            source = ImageIO.read(file.getInputStream());
        } catch (IOException exception) {
            throw invalidImage();
        }
        if (source == null) {
            throw invalidImage();
        }
        if (source.getWidth() > MAX_INPUT_EDGE || source.getHeight() > MAX_INPUT_EDGE) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "IMAGE_TOO_LARGE",
                    "图片尺寸过大，请上传长宽不超过 12000 像素的图片"
            );
        }

        String filename = UUID.randomUUID() + ".jpg";
        Path destination = menuDirectory.resolve(filename);
        Path temporary = menuDirectory.resolve(filename + ".tmp");
        try {
            BufferedImage resized = resizeForMenu(source);
            ImageIO.write(resized, "jpg", temporary.toFile());
            Files.move(
                    temporary,
                    destination,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // Best-effort cleanup after a failed write.
            }
            throw new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "IMAGE_WRITE_FAILED",
                    "菜品图片保存失败"
            );
        } finally {
            source.flush();
        }

        return "/media/menu/" + filename;
    }

    public void deleteIfManaged(String imageUrl) {
        if (imageUrl == null || !MANAGED_IMAGE.matcher(imageUrl).matches()) {
            return;
        }
        Path target = menuDirectory.resolve(Path.of(imageUrl).getFileName()).normalize();
        if (!target.startsWith(menuDirectory)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // The database has already moved to a new image, so cleanup is best-effort.
        }
    }

    private void validateUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "IMAGE_REQUIRED",
                    "请选择要上传的菜品图片"
            );
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "IMAGE_TOO_LARGE",
                    "图片不能超过 5MB"
            );
        }
    }

    private BufferedImage resizeForMenu(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        double scale = Math.min(1.0, (double) MAX_OUTPUT_EDGE / Math.max(width, height));
        int outputWidth = Math.max(1, (int) Math.round(width * scale));
        int outputHeight = Math.max(1, (int) Math.round(height * scale));

        BufferedImage output = new BufferedImage(
                outputWidth,
                outputHeight,
                BufferedImage.TYPE_INT_RGB
        );
        Graphics2D graphics = output.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, outputWidth, outputHeight);
            graphics.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );
            graphics.setRenderingHint(
                    RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY
            );
            graphics.drawImage(source, 0, 0, outputWidth, outputHeight, null);
        } finally {
            graphics.dispose();
        }
        return output;
    }

    private ApiException invalidImage() {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_IMAGE",
                "仅支持有效的 JPG 或 PNG 图片"
        );
    }
}
