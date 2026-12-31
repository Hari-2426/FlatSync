package com.flatsync.user.service;

import com.flatsync.user.responsedtos.UserResponseDTO;

import java.util.UUID;

public interface UserService {

    UserResponseDTO getCurrentUser(UUID userId);
}
