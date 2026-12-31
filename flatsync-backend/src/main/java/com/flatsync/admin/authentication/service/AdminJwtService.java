package com.flatsync.admin.authentication.service;

import com.flatsync.admin.authentication.entity.AdminSession;
import com.flatsync.user.entity.User;

public interface AdminJwtService {
    String generateAccessToken(User admin, AdminSession session);
    long getAccessTokenExpirationSeconds();
    String getAdminAudience();
}
