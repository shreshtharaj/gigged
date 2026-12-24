package com.gigged.identity.profile;

import com.gigged.common.error.ApiException;
import com.gigged.media.ObjectStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProfileImageStorageService {
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final long MAX_PIXELS = 16_000_000;
    private static final int MAX_DIMENSION = 6000;
    private static final int MAX_OUTPUT_DIMENSION = 1200;

    private final Path uploadDirectory;
    private final ObjectStorageService objectStorage;

    @Autowired
    public ProfileImageStorageService(
            @Value("${gigged.media.directory:uploads}") String uploadDirectory,
            ObjectStorageService objectStorage
    ) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
        this.objectStorage = objectStorage;
        if (objectStorage == null || !objectStorage.isEnabled()) {
            try {
                Files.createDirectories(this.uploadDirectory);
            } catch (IOException exception) {
                throw new IllegalStateException("The profile media directory could not be initialized.", exception);
            }
        }
    }

    public ProfileImageStorageService(@Value("${gigged.media.directory:uploads}") String uploadDirectory) {
        this(uploadDirectory, null);
    }

    public String store(UUID userId, MultipartFile upload) {
        if (upload == null || upload.isEmpty() || upload.getSize() > MAX_FILE_SIZE) {
            throw invalidImage();
        }
        String contentType = upload.getContentType();
        if (!"image/jpeg".equalsIgnoreCase(contentType) && !"image/png".equalsIgnoreCase(contentType)) {
            throw invalidImage();
        }

        BufferedImage image;
        try {
            image = decode(upload.getBytes(), contentType);
        } catch (IOException exception) {
            throw invalidImage();
        }

        BufferedImage resized = resize(image);
        String fileName = userId + ".jpg";
        if (objectStorage != null && objectStorage.isEnabled()) {
            objectStorage.put("media/" + fileName, toJpegBytes(resized), "image/jpeg");
            return "/media/" + fileName + "?v=" + System.currentTimeMillis();
        }
        Path target = uploadDirectory.resolve(fileName).normalize();
        if (!target.startsWith(uploadDirectory)) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "PROFILE_IMAGE_STORAGE_FAILED", "The profile image could not be saved.");
        }

        Path temporaryFile = null;
        try {
            Files.createDirectories(uploadDirectory);
            temporaryFile = Files.createTempFile(uploadDirectory, userId + "-", ".jpg");
            if (!ImageIO.write(resized, "jpg", temporaryFile.toFile())) {
                throw new IOException("No JPEG writer is available.");
            }
            Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING);
            return "/media/" + userId + ".jpg?v=" + System.currentTimeMillis();
        } catch (IOException exception) {
            if (temporaryFile != null) {
                try {
                    Files.deleteIfExists(temporaryFile);
                } catch (IOException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "PROFILE_IMAGE_STORAGE_FAILED", "The profile image could not be saved.");
        }
    }

    public Path getUploadDirectory() {
        return uploadDirectory;
    }

    private byte[] toJpegBytes(BufferedImage image) {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (!ImageIO.write(image, "jpg", output)) {
                throw new IOException("No JPEG writer is available.");
            }
            return output.toByteArray();
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "PROFILE_IMAGE_STORAGE_FAILED", "The profile image could not be saved.");
        }
    }

    private BufferedImage decode(byte[] bytes, String contentType) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (input == null) {
                throw new IOException("Image data is unreadable.");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new IOException("Unsupported image format.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                boolean matchesContentType = ("jpeg".equals(format) || "jpg".equals(format))
                        ? "image/jpeg".equalsIgnoreCase(contentType)
                        : "png".equals(format) && "image/png".equalsIgnoreCase(contentType);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (!matchesContentType || width < 1 || height < 1
                        || width > MAX_DIMENSION || height > MAX_DIMENSION
                        || (long) width * height > MAX_PIXELS) {
                    throw new IOException("Image dimensions or format are not supported.");
                }
                BufferedImage image = reader.read(0);
                if (image == null) {
                    throw new IOException("Image data is unreadable.");
                }
                return image;
            } finally {
                reader.dispose();
            }
        }
    }

    private BufferedImage resize(BufferedImage source) {
        double scale = Math.min(1.0, (double) MAX_OUTPUT_DIMENSION / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        BufferedImage output = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = output.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setColor(java.awt.Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return output;
    }

    private ApiException invalidImage() {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PROFILE_IMAGE",
                "Choose a JPEG or PNG image smaller than 5 MB and within the supported image dimensions."
        );
    }
}
