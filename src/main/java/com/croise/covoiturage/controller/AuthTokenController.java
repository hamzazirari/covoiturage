package com.croise.covoiturage.controller;

import com.croise.covoiturage.dto.LoginRequestDTO;
import com.croise.covoiturage.dto.RefreshRequestDTO;
import com.croise.covoiturage.dto.TokensResponseDTO;
import com.croise.covoiturage.service.AuthTokenService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthTokenController {

    private final AuthTokenService authTokenService;

    @PostMapping("/login")
    @Operation(summary = "Se connecter", description = "Renvoie un Access Token (15 min) et un Refresh Token (7 jours).")
    public ResponseEntity<TokensResponseDTO> login(@Valid @RequestBody LoginRequestDTO dto) {
        return ResponseEntity.ok(authTokenService.login(dto.email(), dto.motDePasse()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renouveler l'Access Token", description = "Rotation : l'ancien Refresh Token est invalidé, un nouveau couple est renvoyé.")
    public ResponseEntity<TokensResponseDTO> refresh(@Valid @RequestBody RefreshRequestDTO dto) {
        return ResponseEntity.ok(authTokenService.refresh(dto.refreshToken()));
    }

    @PostMapping("/logout")
    @Operation(summary = "Se déconnecter", description = "Révoque le Refresh Token fourni.")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequestDTO dto) {
        authTokenService.logout(dto.refreshToken());
        return ResponseEntity.noContent().build();
    }
}