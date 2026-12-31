package com.flatsync.integration.fileupload.controller;

import com.flatsync.common.constants.AppConstants;
import com.flatsync.integration.fileupload.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping(AppConstants.API_V1 + "/files/avatars")
@RequiredArgsConstructor
@Tag(name = "Files", description = "Authenticated profile image retrieval")
public class FileUploadController {

    private final FileStorageService fileStorageService;

    @GetMapping("/{fileKey}")
    @Operation(
            summary = "Fetch a stored profile image (authenticated)",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<Resource> getAvatar(@PathVariable String fileKey) {
        FileStorageService.LoadedFile loaded = fileStorageService.loadAvatar(fileKey);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(loaded.resource());
    }
}
