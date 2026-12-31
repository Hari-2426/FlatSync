package com.flatsync.integration.fileupload;

import com.flatsync.integration.fileupload.exception.FileUploadException;
import com.flatsync.integration.fileupload.validator.ImageFileValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageFileValidatorTest {

    private ImageFileValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ImageFileValidator();
        ReflectionTestUtils.setField(validator, "maxAvatarBytes", 5_242_880L);
    }

    @Test
    void acceptsValidPngMagicBytes() {
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", png);

        ImageFileValidator.ValidatedImage result = validator.validate(file);
        assertThat(result.extension()).isEqualTo("png");
        assertThat(result.contentType()).isEqualTo("image/png");
    }

    @Test
    void rejectsSpoofedTextFileWithPngExtension() {
        MockMultipartFile fake = new MockMultipartFile(
                "file", "malware.png", "image/png", "not-actually-an-image-content".getBytes());

        assertThatThrownBy(() -> validator.validate(fake))
                .isInstanceOf(FileUploadException.class)
                .hasMessageContaining("JPG");
    }

    @Test
    void rejectsDirectoryTraversalFilename() {
        byte[] jpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0, 0, 0};
        MockMultipartFile bad = new MockMultipartFile("file", "../evil.jpg", "image/jpeg", jpeg);

        assertThatThrownBy(() -> validator.validate(bad))
                .isInstanceOf(FileUploadException.class)
                .hasMessageContaining("Invalid file name");
    }
}
