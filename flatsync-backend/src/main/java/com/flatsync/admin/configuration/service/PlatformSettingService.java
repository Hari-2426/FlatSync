package com.flatsync.admin.configuration.service;

import com.flatsync.admin.configuration.requestdtos.UpdatePlatformSettingRequestDTO;
import com.flatsync.admin.configuration.responsedtos.PlatformSettingResponseDTO;

import java.util.List;
import java.util.UUID;

public interface PlatformSettingService {
    List<PlatformSettingResponseDTO> listAll();
    PlatformSettingResponseDTO update(UUID superAdminId, String key, UpdatePlatformSettingRequestDTO request);
    int getIntSetting(String key, int fallback);
    boolean getBoolSetting(String key, boolean fallback);
}
