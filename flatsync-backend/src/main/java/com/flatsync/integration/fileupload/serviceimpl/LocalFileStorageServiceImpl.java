package com.flatsync.integration.fileupload.serviceimpl;

import com.flatsync.integration.fileupload.exception.FileUploadException;
import com.flatsync.integration.fileupload.responsedtos.StoredFileDTO;
import com.flatsync.integration.fileupload.service.FileStorageService;
import com.flatsync.integration.fileupload.validator.ImageFileValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Local disk storage implementation for development.
 * Implements FileStorageService so Cloudinary or S3 can be dropped in later.
 * Keeps avatars and listing images isolated in separate directories.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LocalFileStorageServiceImpl implements FileStorageService {

    private static final Pattern SAFE_KEY_PATTERN = Pattern.compile("^[a-f0-9\\-]{36}\\.(jpg|png|webp)$");
    private static final Pattern SAFE_LISTING_KEY_PATTERN =
            Pattern.compile("^[a-f0-9\\-]{36}/[a-f0-9\\-]{36}\\.(jpg|png|webp)$");
    private static final int MAX_DIMENSION = 8000;

    private final ImageFileValidator imageFileValidator;

    @Value("${app.storage.upload-dir:uploads/avatars}")
    private String uploadDir;

    @Value("${app.storage.listing-upload-dir:uploads/listings}")
    private String listingUploadDir;

    @Override
    public StoredFileDTO storeAvatar(MultipartFile file) {
        ImageFileValidator.ValidatedImage validated = imageFileValidator.validate(file);
        Path root = resolveRoot(uploadDir);
        String fileKey = UUID.randomUUID() + "." + validated.extension();
        Path target = root.resolve(fileKey).normalize();

        if (!target.startsWith(root)) {
            throw new FileUploadException("INVALID_PATH", "Invalid storage path.", HttpStatus.BAD_REQUEST);
        }

        try {
            Files.createDirectories(root);
            try (InputStream is = file.getInputStream()) {
                Files.copy(is, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return StoredFileDTO.builder()
                    .fileKey(fileKey)
                    .contentType(validated.contentType())
                    .sizeBytes(file.getSize())
                    .build();
        } catch (IOException ex) {
            log.error("Failed to store uploaded avatar file");
            throw new FileUploadException("STORAGE_ERROR",
                    "Could not save profile picture. Please try again.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public LoadedFile loadAvatar(String fileKey) {
        if (fileKey == null || !SAFE_KEY_PATTERN.matcher(fileKey).matches()) {
            throw new FileUploadException("INVALID_FILE_KEY", "Invalid image reference.", HttpStatus.BAD_REQUEST);
        }
        return loadFromRoot(uploadDir, fileKey, "Profile picture not found.");
    }

    @Override
    public void deleteAvatar(String fileKey) {
        if (fileKey == null || !SAFE_KEY_PATTERN.matcher(fileKey).matches()) {
            return;
        }
        deleteFromRoot(uploadDir, fileKey);
    }

    @Override
    public StoredListingImageDTO storeListingImage(UUID listingId, MultipartFile file) {
        ImageFileValidator.ValidatedImage validated = imageFileValidator.validate(file);
        byte[] rawBytes;
        try {
            rawBytes = file.getBytes();
        } catch (IOException ex) {
            throw new FileUploadException("FILE_READ_ERROR",
                    "Could not read uploaded image.", HttpStatus.BAD_REQUEST);
        }

        Integer width = null;
        Integer height = null;
        byte[] bytesToStore = rawBytes;

        // Decode image for integrity & safe dimension checks, and strip EXIF/metadata
        // on JPEG and PNG by re-encoding through ImageIO. (Standard JDK lacks a WebP writer;
        // WebP is validated by signature and stored safely if no reader plugin is registered.)
        try {
            BufferedImage decoded = ImageIO.read(new ByteArrayInputStream(rawBytes));
            if (decoded != null) {
                width = decoded.getWidth();
                height = decoded.getHeight();
                if (width <= 0 || height <= 0 || width > MAX_DIMENSION || height > MAX_DIMENSION) {
                    throw new FileUploadException("INVALID_DIMENSIONS",
                            "Image dimensions must be between 1px and 8000px.", HttpStatus.BAD_REQUEST);
                }
                if ("jpg".equals(validated.extension()) || "png".equals(validated.extension())) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    String format = "jpg".equals(validated.extension()) ? "jpeg" : "png";
                    BufferedImage outputImage = decoded;
                    if ("jpeg".equals(format) && decoded.getColorModel().hasAlpha()) {
                        outputImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
                        outputImage.createGraphics().drawImage(decoded, 0, 0, java.awt.Color.WHITE, null);
                    }
                    if (ImageIO.write(outputImage, format, baos)) {
                        bytesToStore = baos.toByteArray();
                    }
                }
            } else if (!"webp".equals(validated.extension())) {
                throw new FileUploadException("INVALID_IMAGE",
                        "Uploaded file could not be decoded as a valid image.", HttpStatus.BAD_REQUEST);
            }
        } catch (FileUploadException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new FileUploadException("INVALID_IMAGE",
                    "Uploaded file is corrupted or unsupported.", HttpStatus.BAD_REQUEST);
        }

        String relativeKey = listingId + "/" + UUID.randomUUID() + "." + validated.extension();
        Path root = resolveRoot(listingUploadDir);
        Path target = root.resolve(relativeKey).normalize();
        if (!target.startsWith(root)) {
            throw new FileUploadException("INVALID_PATH", "Invalid storage path.", HttpStatus.BAD_REQUEST);
        }

        try {
            Files.createDirectories(target.getParent());
            Files.write(target, bytesToStore);
            return new StoredListingImageDTO(
                    relativeKey,
                    validated.contentType(),
                    bytesToStore.length,
                    width,
                    height
            );
        } catch (IOException ex) {
            log.error("Failed to store listing image for listingId={}", listingId);
            throw new FileUploadException("STORAGE_ERROR",
                    "Could not save property photograph. Please try again.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public LoadedFile loadListingImage(String storageKey) {
        if (storageKey == null || !SAFE_LISTING_KEY_PATTERN.matcher(storageKey).matches()) {
            throw new FileUploadException("INVALID_FILE_KEY", "Invalid listing image reference.", HttpStatus.BAD_REQUEST);
        }
        return loadFromRoot(listingUploadDir, storageKey, "Listing image not found.");
    }

    @Override
    public void deleteListingImage(String storageKey) {
        if (storageKey == null || !SAFE_LISTING_KEY_PATTERN.matcher(storageKey).matches()) {
            return;
        }
        deleteFromRoot(listingUploadDir, storageKey);
    }

    private LoadedFile loadFromRoot(String dir, String relativeKey, String notFoundMessage) {
        Path root = resolveRoot(dir);
        Path target = root.resolve(relativeKey).normalize();
        if (!target.startsWith(root) || !Files.exists(target)) {
            throw new FileUploadException("FILE_NOT_FOUND", notFoundMessage, HttpStatus.NOT_FOUND);
        }

        try {
            Resource resource = new UrlResource(target.toUri());
            String contentType = switch (relativeKey.substring(relativeKey.lastIndexOf('.') + 1)) {
                case "png" -> "image/png";
                case "webp" -> "image/webp";
                default -> "image/jpeg";
            };
            return new LoadedFile(resource, contentType);
        } catch (IOException ex) {
            throw new FileUploadException("FILE_READ_ERROR", "Could not read image file.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void deleteFromRoot(String dir, String relativeKey) {
        try {
            Path root = resolveRoot(dir);
            Path target = root.resolve(relativeKey).normalize();
            if (target.startsWith(root)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ex) {
            log.warn("Could not remove stored fileKey={}", relativeKey);
        }
    }

    private Path resolveRoot(String dir) {
        return Paths.get(dir).toAbsolutePath().normalize();
    }
}
