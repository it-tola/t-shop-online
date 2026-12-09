package com.it_tola.tola_store.security.jwt.service;

import com.it_tola.tola_store.common.entity.User;
import org.springframework.security.core.userdetails.UserDetails;

public interface JwtService {

    String generateAccessToken(User user);

    String generateRefreshToken(User user);

    String extractUsername(String token);

    boolean isValid(String token, UserDetails userDetails);

    boolean isValidRefreshToken(String token, UserDetails userDetails);

}
