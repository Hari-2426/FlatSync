package com.flatsync.integration.fileupload.validator;

import com.flatsync.integration.fileupload.exception.FileUploadException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;

/**
 * Validates uploaded profile images strictly by size, extension, AND binary magic bytes.
 * Never trusts Content-Type headers or filenames alone.
 */
@Component
public class ImageFileValidator {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    @Value("${app.storage.max-avatar-bytes:5242880}")
    private long maxAvatarBytes;

    public ValidatedImage validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileUploadException("EMPTY_FILE", "Please choose an image file to upload.", HttpStatus.BAD_REQUEST);
        }

        if (file.getSize() > maxAvatarBytes) {
            throw new FileUploadException("FILE_TOO_LARGE",
                    "Image file must be 5MB or smaller.", HttpStatus.PAYLOAD_TOO_LARGE);
        }

        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        if (originalName.contains("..") || originalName.contains("/") || originalName.contains("\\")) {
            throw new FileUploadException("INVALID_FILENAME",
                    "Invalid file name.", HttpStatus.BAD_REQUEST);
        }

        String detectedExtension;
        String detectedContentType;
        byte[] header = new byte[12];
        try (InputStream is = file.getInputStream()) {
            int read = is.read(header);
            if (read < 12) {
                throw new FileUploadException("INVALID_IMAGE",
                        "Uploaded file is not a valid image.", HttpStatus.BAD_REQUEST);
            }
        } catch (IOException ex) {
            throw new FileUploadException("FILE_READ_ERROR",
                    "Could not read uploaded image.", HttpStatus.BAD_REQUEST);
        }

        if (isJpeg(header)) {
            detectedExtension = "jpg";
            detectedContentType = "image/jpeg";
        } else if (isPng(header)) {
            detectedExtension = "png";
            detectedContentType = "image/png";
        } else if (isWebp(header)) {
            detectedExtension = "webp";
            detectedContentType = "image/webp";
        } else {
            throw new FileUploadException("UNSUPPORTED_IMAGE_TYPE",
                    "Only JPG, JPEG, PNG, and WebP images are supported.", HttpStatus.BAD_REQUEST);
        }

        int dot = originalName.lastIndexOf('.');
        if (dot >= 0) {
            String ext = originalName.substring(dot + 1).toLowerCase();
            if (!ALLOWED_EXTENSIONS.contains(ext)) {
                throw new FileUploadException("UNSUPPORTED_IMAGE_TYPE",
                        "Only JPG, JPEG, PNG, and WebP images are supported.", HttpStatus.BAD_REQUEST);
            }
        }

        return new ValidatedImage(detectedExtension, detectedContentType);
    }

    private boolean isJpeg(byte[] b) {
        return (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] b) {
        return (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
    }

    private boolean isWebp(byte[] b) {
        return b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
    }

    public record ValidatedImage(String extension, String contentType) {
    }
}
