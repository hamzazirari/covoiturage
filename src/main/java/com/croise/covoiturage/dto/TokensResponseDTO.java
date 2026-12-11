package com.croise.covoiturage.dto;

public record TokensResponseDTO(
        String accessToken,
        String refreshToken
) {}