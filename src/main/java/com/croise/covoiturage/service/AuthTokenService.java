package com.croise.covoiturage.service;

import com.croise.covoiturage.dto.TokensResponseDTO;

public interface AuthTokenService {
    TokensResponseDTO login(String email, String motDePasse);
    TokensResponseDTO refresh(String refreshToken);
    void logout(String refreshToken);
}