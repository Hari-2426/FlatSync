package com.flatsync.notification.mapper;

import com.flatsync.notification.entity.Notification;
import com.flatsync.notification.entity.NotificationPreference;
import com.flatsync.notification.responsedtos.NotificationPreferenceResponseDTO;
import com.flatsync.notification.responsedtos.NotificationResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    @Mapping(target = "actorId", expression = "java(n.getActor() != null ? n.getActor().getId() : null)")
    @Mapping(target = "actorName", expression = "java(n.getActor() != null ? n.getActor().getFullName() : null)")
    @Mapping(target = "actorAvatarUrl", ignore = true)
    @Mapping(target = "type", source = "notificationType")
    @Mapping(target = "category", source = "notificationCategory")
    NotificationResponseDTO toResponseDTO(Notification n);

    @Mapping(target = "mandatorySecurityEnabled", constant = "true")
    NotificationPreferenceResponseDTO toPreferenceDTO(NotificationPreference pref);
}
