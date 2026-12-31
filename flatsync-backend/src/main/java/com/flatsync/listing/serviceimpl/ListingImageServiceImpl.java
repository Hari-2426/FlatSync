package com.flatsync.listing.serviceimpl;

import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.integration.fileupload.service.FileStorageService;
import com.flatsync.listing.constants.ListingConstants;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingImage;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.entity.ListingRevisionImageId;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.exception.ListingAccessDeniedException;
import com.flatsync.listing.exception.ListingNotFoundException;
import com.flatsync.listing.mapper.ListingMapper;
import com.flatsync.listing.repository.ListingImageRepository;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.requestdtos.ReorderListingImagesRequestDTO;
import com.flatsync.listing.responsedtos.ListingImageResponseDTO;
import com.flatsync.listing.service.ListingDraftService;
import com.flatsync.listing.service.ListingImageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ListingImageServiceImpl implements ListingImageService {

    private final ListingRepository listingRepository;
    private final ListingImageRepository imageRepository;
    private final ListingRevisionImageRepository revisionImageRepository;
    private final ListingDraftService draftService;
    private final FileStorageService fileStorageService;
    private final ListingMapper listingMapper;

    @Override
    @Transactional
    public ListingImageResponseDTO uploadImage(UUID ownerId, UUID listingId, MultipartFile file) {
        FlatListing listing = draftService.getOwnedListingOrThrow(ownerId, listingId);
        FlatListingRevision rev = draftService.getOrCreateEditableRevision(listing);

        List<ListingRevisionImage> currentImages = revisionImageRepository.findAllByRevisionIdWithImage(rev.getId());
        if (currentImages.size() >= ListingConstants.MAX_IMAGES_PER_LISTING) {
            throw new BadRequestException("MAX_IMAGES_REACHED",
                    "You can upload up to " + ListingConstants.MAX_IMAGES_PER_LISTING + " photographs per listing.");
        }

        FileStorageService.StoredListingImageDTO stored = fileStorageService.storeListingImage(listingId, file);
        try {
            ListingImage image = imageRepository.saveAndFlush(ListingImage.builder()
                    .listing(listing)
                    .storageKey(stored.storageKey())
                    .contentType(stored.contentType())
                    .fileSize(stored.sizeBytes())
                    .width(stored.width())
                    .height(stored.height())
                    .build());

            boolean isFirst = currentImages.isEmpty();
            int nextOrder = currentImages.isEmpty()
                    ? 0
                    : currentImages.stream().mapToInt(ListingRevisionImage::getDisplayOrder).max().orElse(-1) + 1;

            ListingRevisionImage link = revisionImageRepository.saveAndFlush(ListingRevisionImage.builder()
                    .revisionId(rev.getId())
                    .imageId(image.getId())
                    .revision(rev)
                    .image(image)
                    .displayOrder(nextOrder)
                    .cover(isFirst)
                    .build());

            return ListingImageResponseDTO.builder()
                    .id(image.getId())
                    .url(listingMapper.buildImageUrl(listingId, image.getId()))
                    .contentType(image.getContentType())
                    .fileSize(image.getFileSize())
                    .width(image.getWidth())
                    .height(image.getHeight())
                    .displayOrder(link.getDisplayOrder())
                    .cover(link.isCover())
                    .build();
        } catch (RuntimeException ex) {
            // Avoid orphaned file on disk if DB transaction fails
            fileStorageService.deleteListingImage(stored.storageKey());
            throw ex;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public FileStorageService.LoadedFile loadImageForViewer(UUID viewerId, UUID listingId, UUID imageId) {
        FlatListing listing = listingRepository.findByIdWithOwner(listingId)
                .orElseThrow(() -> new ListingNotFoundException("Listing not found."));

        boolean isOwner = viewerId != null && listing.getOwner().getId().equals(viewerId);
        boolean isOwnerActive = listing.getOwner().getAccountStatus() == com.flatsync.user.enums.AccountStatus.ACTIVE;
        boolean isPublishedActive = listing.getStatus() == ListingStatus.ACTIVE
                && listing.getPublishedRevisionId() != null
                && isOwnerActive;

        if (!isOwner && !isPublishedActive) {
            throw new ListingAccessDeniedException("You do not have permission to view this photograph.");
        }

        ListingImage image = imageRepository.findByIdAndListingId(imageId, listingId)
                .orElseThrow(() -> new ResourceNotFoundException("IMAGE_NOT_FOUND", "Listing photograph not found."));

        // Non-owners may only access images linked to the published revision
        if (!isOwner) {
            boolean linkedToPublished = revisionImageRepository.existsById(
                    new ListingRevisionImageId(listing.getPublishedRevisionId(), imageId));
            if (!linkedToPublished) {
                throw new ListingAccessDeniedException("This photograph is not publicly available.");
            }
        }

        return fileStorageService.loadListingImage(image.getStorageKey());
    }

    @Override
    @Transactional
    public List<ListingImageResponseDTO> setCoverImage(UUID ownerId, UUID listingId, UUID imageId) {
        FlatListing listing = draftService.getOwnedListingOrThrow(ownerId, listingId);
        FlatListingRevision rev = draftService.getOrCreateEditableRevision(listing);

        List<ListingRevisionImage> links = revisionImageRepository.findAllByRevisionIdWithImage(rev.getId());
        boolean found = links.stream().anyMatch(l -> l.getImageId().equals(imageId));
        if (!found) {
            throw new ResourceNotFoundException("IMAGE_NOT_FOUND", "Photograph not found on this listing revision.");
        }

        // Unset existing cover first & flush so PostgreSQL partial unique index uq_flri_single_cover never conflicts
        for (ListingRevisionImage link : links) {
            if (link.isCover()) {
                link.setCover(false);
                revisionImageRepository.save(link);
            }
        }
        revisionImageRepository.flush();

        for (ListingRevisionImage link : links) {
            if (link.getImageId().equals(imageId)) {
                link.setCover(true);
                revisionImageRepository.saveAndFlush(link);
                break;
            }
        }

        return listingMapper.mapImages(listingId, revisionImageRepository.findAllByRevisionIdWithImage(rev.getId()));
    }

    @Override
    @Transactional
    public List<ListingImageResponseDTO> reorderImages(
            UUID ownerId, UUID listingId, ReorderListingImagesRequestDTO request) {
        FlatListing listing = draftService.getOwnedListingOrThrow(ownerId, listingId);
        FlatListingRevision rev = draftService.getOrCreateEditableRevision(listing);

        List<ListingRevisionImage> links = revisionImageRepository.findAllByRevisionIdWithImage(rev.getId());
        if (request.getOrderedImageIds().size() != links.size()) {
            throw new BadRequestException("INVALID_IMAGE_ORDER", "Reorder list must contain every photograph on this revision.");
        }

        Map<UUID, ListingRevisionImage> map = new HashMap<>();
        for (ListingRevisionImage link : links) {
            map.put(link.getImageId(), link);
        }

        int order = 0;
        for (UUID imgId : request.getOrderedImageIds()) {
            ListingRevisionImage link = map.get(imgId);
            if (link == null) {
                throw new BadRequestException("INVALID_IMAGE_ORDER", "Invalid image ID in reorder list.");
            }
            link.setDisplayOrder(order++);
            revisionImageRepository.save(link);
        }
        revisionImageRepository.flush();

        return listingMapper.mapImages(listingId, revisionImageRepository.findAllByRevisionIdWithImage(rev.getId()));
    }

    @Override
    @Transactional
    public List<ListingImageResponseDTO> deleteImage(UUID ownerId, UUID listingId, UUID imageId) {
        FlatListing listing = draftService.getOwnedListingOrThrow(ownerId, listingId);
        FlatListingRevision rev = draftService.getOrCreateEditableRevision(listing);

        ListingRevisionImageId linkId = new ListingRevisionImageId(rev.getId(), imageId);
        ListingRevisionImage target = revisionImageRepository.findById(linkId)
                .orElseThrow(() -> new ResourceNotFoundException("IMAGE_NOT_FOUND", "Photograph not found on this listing."));

        boolean wasCover = target.isCover();
        ListingImage imageEntity = imageRepository.findByIdAndListingId(imageId, listingId).orElse(null);

        revisionImageRepository.delete(target);
        revisionImageRepository.flush();

        List<ListingRevisionImage> remaining = revisionImageRepository.findAllByRevisionIdWithImage(rev.getId());
        for (int i = 0; i < remaining.size(); i++) {
            ListingRevisionImage link = remaining.get(i);
            link.setDisplayOrder(i);
            if (wasCover && i == 0) {
                link.setCover(true);
            }
            revisionImageRepository.save(link);
        }
        revisionImageRepository.flush();

        // Only delete image file & metadata if NO other revision (e.g., published snapshot) still references it
        long remainingRefs = revisionImageRepository.countByImageId(imageId);
        if (remainingRefs == 0 && imageEntity != null) {
            String key = imageEntity.getStorageKey();
            imageRepository.delete(imageEntity);
            fileStorageService.deleteListingImage(key);
        }

        return listingMapper.mapImages(listingId, revisionImageRepository.findAllByRevisionIdWithImage(rev.getId()));
    }
}
