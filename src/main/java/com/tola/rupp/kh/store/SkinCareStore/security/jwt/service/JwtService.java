package com.tola.rupp.kh.store.SkinCareStore.security.jwt.service;

import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import org.springframework.security.core.userdetails.UserDetails;

public interface JwtService {

    String generateAccessToken(User user);

    String generateRefreshToken(User user);

    String extractUsername(String token);

    boolean isValid(String token, UserDetails userDetails);

    boolean isValidRefreshToken(String token, UserDetails userDetails);

}
