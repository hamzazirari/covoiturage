package com.croise.covoiturage.service;

import com.croise.covoiturage.dto.InscriptionConducteurRequestDTO;
import com.croise.covoiturage.dto.InscriptionPassagerRequestDTO;
import com.croise.covoiturage.dto.UtilisateurResponseDTO;

public interface AuthService {

    UtilisateurResponseDTO inscrireConducteur(InscriptionConducteurRequestDTO dto);

    UtilisateurResponseDTO inscrirePassager(InscriptionPassagerRequestDTO dto);
}