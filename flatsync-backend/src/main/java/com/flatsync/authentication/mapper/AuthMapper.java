package com.flatsync.authentication.mapper;

import com.flatsync.authentication.responsedtos.LoginResponseDTO;
import com.flatsync.user.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AuthMapper {

    LoginResponseDTO.AuthUserSummaryDTO toUserSummary(User user);
}
