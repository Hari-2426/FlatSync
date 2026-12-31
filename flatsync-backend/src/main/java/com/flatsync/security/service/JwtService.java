package com.flatsync.security.service;

import com.flatsync.user.entity.User;

public interface JwtService {

    String generateAccessToken(User user);

    long getAccessTokenExpirationSeconds();
}
