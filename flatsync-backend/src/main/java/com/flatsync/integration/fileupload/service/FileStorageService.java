package com.flatsync.integration.fileupload.service;

import com.flatsync.integration.fileupload.responsedtos.StoredFileDTO;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface FileStorageService {

    StoredFileDTO storeAvatar(MultipartFile file);

    LoadedFile loadAvatar(String fileKey);

    void deleteAvatar(String fileKey);

    StoredListingImageDTO storeListingImage(UUID listingId, MultipartFile file);

    LoadedFile loadListingImage(String storageKey);

    void deleteListingImage(String storageKey);

    record LoadedFile(Resource resource, String contentType) {
    }

    record StoredListingImageDTO(
            String storageKey,
            String contentType,
            long sizeBytes,
            Integer width,
            Integer height
    ) {
    }
}
