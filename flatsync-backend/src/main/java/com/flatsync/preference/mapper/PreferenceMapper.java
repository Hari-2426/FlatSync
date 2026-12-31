package com.flatsync.preference.mapper;

import com.flatsync.preference.entity.DiscoveryPreference;
import com.flatsync.preference.entity.LifestylePreference;
import com.flatsync.preference.entity.PreferredLocality;
import com.flatsync.preference.responsedtos.DiscoveryPreferenceResponseDTO;
import com.flatsync.preference.responsedtos.LifestylePreferenceResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PreferenceMapper {

    LifestylePreferenceResponseDTO toLifestyleDTO(LifestylePreference entity);

    @Mapping(target = "preferredLocalities", expression = "java(mapLocalities(entity.getPreferredLocalities()))")
    DiscoveryPreferenceResponseDTO toDiscoveryDTO(DiscoveryPreference entity);

    default List<String> mapLocalities(List<PreferredLocality> localities) {
        if (localities == null) return List.of();
        return localities.stream()
                .map(PreferredLocality::getLocalityName)
                .toList();
    }
}
