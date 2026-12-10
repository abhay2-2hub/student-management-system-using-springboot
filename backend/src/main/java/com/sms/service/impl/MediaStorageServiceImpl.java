package com.sms.service.impl;

import com.sms.exception.BadRequestException;
import com.sms.service.MediaStorageService;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MediaStorageServiceImpl implements MediaStorageService {

    private static final int MAX_STEM_LENGTH = 64;

    private final Path mediaDir;

    public MediaStorageServiceImpl(@Value("${app.media.dir:../media}") String mediaDir) {
        this.mediaDir = Paths.get(mediaDir).toAbsolutePath().normalize();
    }

    @Override
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded file must not be empty");
        }

        String safeBaseName = validateAndExtractBaseName(file.getOriginalFilename());
        String uniqueFilename = buildUniqueFilename(safeBaseName);

        try {
            Files.createDirectories(mediaDir);
            Path targetLocation = mediaDir.resolve(uniqueFilename).normalize();
            if (!targetLocation.startsWith(mediaDir)) {
                throw new BadRequestException("Cannot store file outside configured media directory");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/media/" + uniqueFilename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file " + uniqueFilename, ex);
        }
    }

    private String validateAndExtractBaseName(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new BadRequestException("File name must not be blank");
        }
        if (originalFilename.indexOf('\0') >= 0) {
            throw new BadRequestException("Invalid file name");
        }

        String normalized = originalFilename.replace('\\', '/').trim();
        if (normalized.contains("..")) {
            throw new BadRequestException("Invalid file path: " + originalFilename);
        }

        int lastSlash = normalized.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
        if (baseName.isBlank() || ".".equals(baseName)) {
            throw new BadRequestException("File name must not be blank");
        }
        return baseName;
    }

    private String buildUniqueFilename(String baseName) {
        int dotIndex = baseName.lastIndexOf('.');
        String stem;
        String extension = "";

        if (dotIndex > 0 && dotIndex < baseName.length() - 1) {
            stem = baseName.substring(0, dotIndex);
            String cleanExt = baseName.substring(dotIndex + 1)
                    .toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-z0-9]", "");
            if (!cleanExt.isEmpty()) {
                extension = "." + cleanExt;
            }
        } else {
            stem = baseName;
        }

        String safeStem = stem.replaceAll("[^a-zA-Z0-9_-]+", "_")
                .replaceAll("^_+|_+$", "");
        if (safeStem.isEmpty()) {
            safeStem = "file";
        }
        if (safeStem.length() > MAX_STEM_LENGTH) {
            safeStem = safeStem.substring(0, MAX_STEM_LENGTH);
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        return token + "_" + safeStem + extension;
    }
}
