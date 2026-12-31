package com.flatsync.admin.configuration.serviceimpl;

import com.flatsync.admin.audit.enums.AuditOutcome;
import com.flatsync.admin.audit.service.AdminAuditService;
import com.flatsync.admin.configuration.entity.PlatformSetting;
import com.flatsync.admin.configuration.repository.PlatformSettingRepository;
import com.flatsync.admin.configuration.requestdtos.UpdatePlatformSettingRequestDTO;
import com.flatsync.admin.configuration.responsedtos.PlatformSettingResponseDTO;
import com.flatsync.admin.configuration.service.PlatformSettingService;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlatformSettingServiceImpl implements PlatformSettingService {

    private static final Set<String> ALLOWLIST = Set.of(
            "maintenance_mode",
            "user_registration_enabled",
            "property_submission_enabled",
            "admin_invitation_expiry_hours",
            "default_suspension_days",
            "default_announcement_expiry_days"
    );

    private final PlatformSettingRepository repository;
    private final AdminAuditService auditService;

    @Override
    @Transactional(readOnly = true)
    public List<PlatformSettingResponseDTO> listAll() {
        return repository.findAll().stream()
                .filter(s -> ALLOWLIST.contains(s.getSettingKey()))
                .sorted(Comparator.comparing(PlatformSetting::getSettingKey))
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public PlatformSettingResponseDTO update(UUID superAdminId, String key, UpdatePlatformSettingRequestDTO request) {
        if (!ALLOWLIST.contains(key)) {
            throw new BadRequestException("SETTING_NOT_ALLOWED", "This configuration key is not permitted.");
        }
        PlatformSetting setting = repository.findBySettingKey(key)
                .orElseThrow(() -> new ResourceNotFoundException("SETTING_NOT_FOUND", "Platform setting not found."));

        String nextVal = request.getValue().trim();
        validateValue(key, setting.getValueType(), nextVal);

        String oldVal = setting.getSettingValue();
        setting.setSettingValue(nextVal);
        setting.setUpdatedBy(superAdminId);
        repository.saveAndFlush(setting);

        auditService.record(superAdminId, "PLATFORM_SETTING_UPDATED", "PLATFORM_SETTING", setting.getId(),
                Map.of("key", key, "value", oldVal),
                Map.of("key", key, "value", nextVal),
                request.getReason(), AuditOutcome.SUCCESS);
        return toDto(setting);
    }

    @Override
    @Transactional(readOnly = true)
    public int getIntSetting(String key, int fallback) {
        return repository.findBySettingKey(key)
                .map(s -> {
                    try { return Integer.parseInt(s.getSettingValue().trim()); }
                    catch (Exception e) { return fallback; }
                })
                .orElse(fallback);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean getBoolSetting(String key, boolean fallback) {
        return repository.findBySettingKey(key)
                .map(s -> Boolean.parseBoolean(s.getSettingValue().trim()))
                .orElse(fallback);
    }

    private void validateValue(String key, String type, String value) {
        if ("BOOLEAN".equals(type)) {
            if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
                throw new BadRequestException("INVALID_SETTING_VALUE", "Value must be true or false.");
            }
            return;
        }
        if ("INTEGER".equals(type)) {
            int parsed;
            try {
                parsed = Integer.parseInt(value);
            } catch (NumberFormatException ex) {
                throw new BadRequestException("INVALID_SETTING_VALUE", "Value must be a whole number.");
            }
            if ("admin_invitation_expiry_hours".equals(key) && (parsed < 1 || parsed > 168)) {
                throw new BadRequestException("INVALID_SETTING_VALUE", "Invitation expiry must be between 1 and 168 hours.");
            }
            if (("default_suspension_days".equals(key) || "default_announcement_expiry_days".equals(key))
                    && (parsed < 1 || parsed > 365)) {
                throw new BadRequestException("INVALID_SETTING_VALUE", "Duration must be between 1 and 365 days.");
            }
        }
    }

    private PlatformSettingResponseDTO toDto(PlatformSetting s) {
        return PlatformSettingResponseDTO.builder()
                .id(s.getId())
                .key(s.getSettingKey())
                .value(s.getSettingValue())
                .valueType(s.getValueType())
                .description(s.getDescription())
                .updatedBy(s.getUpdatedBy())
                .updatedAt(s.getUpdatedAt())
                .version(s.getVersion())
                .build();
    }
}
