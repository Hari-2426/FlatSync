package com.flatsync.listing.service;

import com.flatsync.integration.fileupload.service.FileStorageService;
import com.flatsync.listing.requestdtos.ReorderListingImagesRequestDTO;
import com.flatsync.listing.responsedtos.ListingImageResponseDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface ListingImageService {

    ListingImageResponseDTO uploadImage(UUID ownerId, UUID listingId, MultipartFile file);

    FileStorageService.LoadedFile loadImageForViewer(UUID viewerId, UUID listingId, UUID imageId);

    List<ListingImageResponseDTO> setCoverImage(UUID ownerId, UUID listingId, UUID imageId);

    List<ListingImageResponseDTO> reorderImages(UUID ownerId, UUID listingId, ReorderListingImagesRequestDTO request);

    List<ListingImageResponseDTO> deleteImage(UUID ownerId, UUID listingId, UUID imageId);
}
