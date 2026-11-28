package com.zaobian.order.image;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MediaController {

    private static final Pattern SAFE_FILENAME =
            Pattern.compile("^[0-9a-fA-F-]{36}\\.jpg$");

    private final Path menuDirectory;

    public MediaController(
            @Value("${app.image.root:../img}") String imageRoot
    ) {
        this.menuDirectory = Path.of(imageRoot)
                .toAbsolutePath()
                .normalize()
                .resolve("menu");
    }

    @GetMapping("/media/menu/{filename}")
    public ResponseEntity<Resource> getMenuImage(@PathVariable String filename)
            throws IOException {
        if (!SAFE_FILENAME.matcher(filename).matches()) {
            return ResponseEntity.notFound().build();
        }

        Path target = menuDirectory.resolve(filename).normalize();
        if (!target.startsWith(menuDirectory) || !Files.isRegularFile(target)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).immutable())
                .header("X-Content-Type-Options", "nosniff")
                .body(new InputStreamResource(Files.newInputStream(target)));
    }
}
