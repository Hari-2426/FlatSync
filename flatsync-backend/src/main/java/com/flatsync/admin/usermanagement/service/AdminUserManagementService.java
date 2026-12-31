package com.flatsync.admin.usermanagement.service;

import com.flatsync.admin.usermanagement.requestdtos.ModerationReasonRequestDTO;
import com.flatsync.admin.usermanagement.requestdtos.SuspendUserRequestDTO;
import com.flatsync.admin.usermanagement.responsedtos.AdminUserDetailDTO;
import com.flatsync.admin.usermanagement.responsedtos.AdminUserRowDTO;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.UUID;

public interface AdminUserManagementService {
    Page<AdminUserRowDTO> listUsers(String search, String status, Boolean emailVerified, String city,
                                    Instant fromDate, Instant toDate, String sort, int page, int size);
    AdminUserDetailDTO getUserDetail(UUID userId);
    void warnUser(UUID adminId, UUID userId, ModerationReasonRequestDTO request);
    AdminUserDetailDTO suspendUser(UUID adminId, UUID userId, SuspendUserRequestDTO request);
    AdminUserDetailDTO reactivateUser(UUID adminId, UUID userId, ModerationReasonRequestDTO request);
    AdminUserDetailDTO deactivateUser(UUID adminId, UUID userId, ModerationReasonRequestDTO request);
    void revokeSessions(UUID adminId, UUID userId);
    int expireTemporarySuspensions();
}
