package com.flatsync.admin.management.service;

import com.flatsync.admin.management.requestdtos.AdminReasonRequestDTO;
import com.flatsync.admin.management.requestdtos.CreateAdminRequestDTO;
import com.flatsync.admin.management.responsedtos.AdminAccountResponseDTO;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface AdminManagementService {
    Page<AdminAccountResponseDTO> listAdministrators(String search, String status, int page, int size);
    AdminAccountResponseDTO getAdministrator(UUID adminId);
    AdminAccountResponseDTO createAdministrator(UUID superAdminId, CreateAdminRequestDTO request);
    AdminAccountResponseDTO resendInvitation(UUID superAdminId, UUID adminId);
    void revokeInvitation(UUID superAdminId, UUID adminId);
    AdminAccountResponseDTO suspendAdministrator(UUID superAdminId, UUID adminId, AdminReasonRequestDTO request);
    AdminAccountResponseDTO reactivateAdministrator(UUID superAdminId, UUID adminId);
    void revokeSessions(UUID superAdminId, UUID adminId);
    AdminAccountResponseDTO deactivateAdministrator(UUID superAdminId, UUID adminId, AdminReasonRequestDTO request);
}
