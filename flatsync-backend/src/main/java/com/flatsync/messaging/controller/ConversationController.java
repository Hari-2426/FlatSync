package com.flatsync.messaging.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.messaging.responsedtos.ConversationSummaryResponseDTO;
import com.flatsync.messaging.responsedtos.UnreadCountResponseDTO;
import com.flatsync.messaging.service.ConversationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/conversations")
@RequiredArgsConstructor
@Tag(name = "Conversations", description = "Private 1-to-1 flatmate conversations and property enquiries")
@SecurityRequirement(name = "bearerAuth")
public class ConversationController {

    private final ConversationService conversationService;

    @GetMapping
    @Operation(summary = "List conversations for the authenticated user")
    public ResponseEntity<ApiResponseDTO<List<ConversationSummaryResponseDTO>>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "ALL") String filter,
            @RequestParam(required = false) String search
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Conversations fetched",
                conversationService.listConversations(userId, filter, search)));
    }

    @GetMapping("/search")
    @Operation(summary = "Search conversations by participant name, property title, or message text")
    public ResponseEntity<ApiResponseDTO<List<ConversationSummaryResponseDTO>>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "ALL") String filter
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Conversations searched",
                conversationService.listConversations(userId, filter, query)));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Retrieve global unread message count across conversations")
    public ResponseEntity<ApiResponseDTO<UnreadCountResponseDTO>> unreadCount(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Unread count fetched",
                conversationService.getUnreadCounts(userId)));
    }

    @GetMapping("/{conversationId}")
    @Operation(summary = "Retrieve authorized summary details for a conversation")
    public ResponseEntity<ApiResponseDTO<ConversationSummaryResponseDTO>> getOne(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID conversationId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Conversation fetched",
                conversationService.getConversationSummary(userId, conversationId)));
    }

    @PostMapping("/flatmate/{profileId}")
    @Operation(summary = "Open or create a flatmate conversation (requires accepted mutual connection)")
    public ResponseEntity<ApiResponseDTO<ConversationSummaryResponseDTO>> openFlatmate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID profileId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Conversation ready",
                conversationService.openOrCreateFlatmateConversation(userId, profileId)));
    }

    @PostMapping("/property/{listingId}")
    @Operation(summary = "Open or create a property enquiry conversation for an active listing")
    public ResponseEntity<ApiResponseDTO<ConversationSummaryResponseDTO>> openPropertyEnquiry(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Enquiry conversation ready",
                conversationService.openOrCreatePropertyEnquiry(userId, listingId)));
    }
}
