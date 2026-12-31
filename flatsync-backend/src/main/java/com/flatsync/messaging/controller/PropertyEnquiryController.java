package com.flatsync.messaging.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.messaging.responsedtos.ConversationSummaryResponseDTO;
import com.flatsync.messaging.service.PropertyEnquiryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/conversations/{conversationId}")
@RequiredArgsConstructor
@Tag(name = "Property Enquiries", description = "Owner acceptance and decline actions for property enquiry conversations")
@SecurityRequirement(name = "bearerAuth")
public class PropertyEnquiryController {

    private final PropertyEnquiryService propertyEnquiryService;

    @PatchMapping("/accept")
    @Operation(summary = "Listing owner accepts a pending property enquiry")
    public ResponseEntity<ApiResponseDTO<ConversationSummaryResponseDTO>> accept(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID conversationId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Enquiry accepted",
                propertyEnquiryService.acceptEnquiry(userId, conversationId)));
    }

    @PatchMapping("/decline")
    @Operation(summary = "Listing owner declines a pending property enquiry")
    public ResponseEntity<ApiResponseDTO<ConversationSummaryResponseDTO>> decline(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID conversationId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Enquiry declined",
                propertyEnquiryService.declineEnquiry(userId, conversationId)));
    }
}
