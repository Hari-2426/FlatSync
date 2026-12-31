package com.flatsync.user.mapper;

import com.flatsync.user.entity.User;
import com.flatsync.user.responsedtos.UserResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "onboardingCompleted", ignore = true)
    UserResponseDTO toResponseDTO(User user);
}
