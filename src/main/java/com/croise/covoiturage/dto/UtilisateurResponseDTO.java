package com.croise.covoiturage.dto;

import com.croise.covoiturage.enums.Role;

public record UtilisateurResponseDTO(
        Long id,
        String email,
        Role role,
        Long profilId     // id du Conducteur ou du Passager lié
) {}