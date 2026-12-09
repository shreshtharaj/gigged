package com.gigged.feed.service;

import com.gigged.common.error.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

@Service
public class FeedMediaStorageService {
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;
    private static final long MAX_VIDEO_SIZE = 25 * 1024 * 1024;
    private static final long MAX_PIXELS = 16_000_000;
    private static final int MAX_DIMENSION = 6000;
    private static final int MAX_OUTPUT_DIMENSION = 2000;

    private final Path uploadDirectory;

    public FeedMediaStorageService(@Value("${gigged.media.directory:uploads}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadDirectory);
        } catch (IOException exception) {
            throw new IllegalStateException("The feed media directory could not be initialized.", exception);
        }
    }

    public StoredMedia store(MultipartFile upload) {
        if (upload == null || upload.isEmpty()) {
            throw invalidMedia();
        }
        String contentType = upload.getContentType() == null
                ? ""
                : upload.getContentType().toLowerCase(Locale.ROOT);
        try {
            byte[] bytes = upload.getBytes();
            if ("image/jpeg".equals(contentType) || "image/png".equals(contentType)) {
                if (bytes.length > MAX_IMAGE_SIZE) {
                    throw invalidMedia();
                }
                BufferedImage image = decodeImage(bytes, contentType);
                return storeImage(image);
            }
            if ("video/mp4".equals(contentType) || "video/webm".equals(contentType)) {
                if (bytes.length > MAX_VIDEO_SIZE || !hasVideoSignature(bytes, contentType)) {
                    throw invalidMedia();
                }
                String extension = "video/mp4".equals(contentType) ? ".mp4" : ".webm";
                return storeBytes(bytes, extension, contentType);
            }
        } catch (IOException exception) {
            throw invalidMedia();
        }
        throw invalidMedia();
    }

    public void delete(String mediaUrl) {
        String prefix = "/media/";
        if (mediaUrl == null || !mediaUrl.startsWith(prefix)) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "FEED_MEDIA_DELETE_FAILED", "The feed media could not be removed.");
        }
        String fileName = mediaUrl.substring(prefix.length());
        if (!fileName.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\\.(jpg|mp4|webm)")) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "FEED_MEDIA_DELETE_FAILED", "The feed media could not be removed.");
        }
        Path target = uploadDirectory.resolve(fileName).normalize();
        if (!target.startsWith(uploadDirectory)) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "FEED_MEDIA_DELETE_FAILED", "The feed media could not be removed.");
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "FEED_MEDIA_DELETE_FAILED", "The feed media could not be removed.");
        }
    }

    private StoredMedia storeImage(BufferedImage source) throws IOException {
        BufferedImage resized = resize(source);
        String fileName = UUID.randomUUID() + ".jpg";
        Path target = uploadDirectory.resolve(fileName).normalize();
        if (!target.startsWith(uploadDirectory)) {
            throw storageFailure();
        }
        Path temporaryFile = null;
        try {
            temporaryFile = Files.createTempFile(uploadDirectory, "feed-", ".jpg");
            if (!ImageIO.write(resized, "jpg", temporaryFile.toFile())) {
                throw new IOException("No JPEG writer is available.");
            }
            Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING);
            return new StoredMedia("/media/" + fileName, "image/jpeg");
        } catch (IOException exception) {
            deleteTemporaryFile(temporaryFile, exception);
            throw storageFailure();
        }
    }

    private StoredMedia storeBytes(byte[] bytes, String extension, String contentType) throws IOException {
        String fileName = UUID.randomUUID() + extension;
        Path target = uploadDirectory.resolve(fileName).normalize();
        if (!target.startsWith(uploadDirectory)) {
            throw storageFailure();
        }
        Path temporaryFile = null;
        try {
            temporaryFile = Files.createTempFile(uploadDirectory, "feed-", extension);
            Files.write(temporaryFile, bytes);
            Files.move(temporaryFile, target, StandardCopyOption.REPLACE_EXISTING);
            return new StoredMedia("/media/" + fileName, contentType);
        } catch (IOException exception) {
            deleteTemporaryFile(temporaryFile, exception);
            throw storageFailure();
        }
    }

    private BufferedImage decodeImage(byte[] bytes, String contentType) throws IOException {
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
                        ? "image/jpeg".equals(contentType)
                        : "png".equals(format) && "image/png".equals(contentType);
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

    private static boolean hasVideoSignature(byte[] bytes, String contentType) {
        if ("video/mp4".equals(contentType)) {
            return bytes.length >= 8
                    && bytes[4] == 'f' && bytes[5] == 't' && bytes[6] == 'y' && bytes[7] == 'p';
        }
        return bytes.length >= 4
                && (bytes[0] & 0xff) == 0x1a
                && (bytes[1] & 0xff) == 0x45
                && (bytes[2] & 0xff) == 0xdf
                && (bytes[3] & 0xff) == 0xa3;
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
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return output;
    }

    private static void deleteTemporaryFile(Path temporaryFile, IOException exception) {
        if (temporaryFile == null) {
            return;
        }
        try {
            Files.deleteIfExists(temporaryFile);
        } catch (IOException cleanupException) {
            exception.addSuppressed(cleanupException);
        }
    }

    private ApiException invalidMedia() {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_FEED_MEDIA",
                "Upload a JPEG or PNG image under 5 MB, or an MP4 or WebM video under 25 MB."
        );
    }

    private ApiException storageFailure() {
        return new ApiException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "FEED_MEDIA_STORAGE_FAILED",
                "The feed media could not be saved."
        );
    }

    public record StoredMedia(String url, String contentType) {
    }
}
