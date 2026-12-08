package com.croise.covoiturage.controller;

import com.croise.covoiturage.dto.InscriptionConducteurRequestDTO;
import com.croise.covoiturage.dto.InscriptionPassagerRequestDTO;
import com.croise.covoiturage.dto.UtilisateurResponseDTO;
import com.croise.covoiturage.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification", description = "Inscription des conducteurs et passagers. Codes HTTP : 201 (créé), 400 (validation), 409 (email/permis déjà utilisé).")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register/conducteur")
    @Operation(summary = "Inscrire un conducteur", description = "Crée le profil conducteur et le compte utilisateur lié. Rôle CONDUCTEUR attribué automatiquement.")
    public ResponseEntity<UtilisateurResponseDTO> inscrireConducteur(
            @Valid @RequestBody InscriptionConducteurRequestDTO dto) {
        UtilisateurResponseDTO reponse = authService.inscrireConducteur(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(reponse);
    }

    @PostMapping("/register/passager")
    @Operation(summary = "Inscrire un passager", description = "Crée le profil passager et le compte utilisateur lié. Rôle PASSAGER attribué automatiquement.")
    public ResponseEntity<UtilisateurResponseDTO> inscrirePassager(
            @Valid @RequestBody InscriptionPassagerRequestDTO dto) {
        UtilisateurResponseDTO reponse = authService.inscrirePassager(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(reponse);
    }
}