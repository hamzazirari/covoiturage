package com.croise.covoiturage.service.impl;

import com.croise.covoiturage.dto.TokensResponseDTO;
import com.croise.covoiturage.entity.RefreshToken;
import com.croise.covoiturage.entity.Utilisateur;
import com.croise.covoiturage.exception.AccesInterditException;
import com.croise.covoiturage.exception.AuthentificationEchoueeException;
import com.croise.covoiturage.exception.RessourceNotFoundException;
import com.croise.covoiturage.repository.RefreshTokenRepository;
import com.croise.covoiturage.repository.UtilisateurRepository;
import com.croise.covoiturage.security.JwtService;
import com.croise.covoiturage.service.AuthTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthTokenServiceImpl implements AuthTokenService {

    private final UtilisateurRepository utilisateurRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${jwt.refresh-token-expiration}")
    private long refreshTokenExpiration;

    @Override
    @Transactional
    public TokensResponseDTO login(String email, String motDePasse) {

        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new AuthentificationEchoueeException("Email ou mot de passe incorrect"));

        if (!passwordEncoder.matches(motDePasse, utilisateur.getMotDePasse())) {
            throw new AuthentificationEchoueeException("Email ou mot de passe incorrect");
        }

        return genererEtSauvegarderTokens(utilisateur);
    }

    @Override
    @Transactional
    public TokensResponseDTO refresh(String ancienRefreshToken) {

        RefreshToken token = refreshTokenRepository.findByToken(ancienRefreshToken)
                .orElseThrow(() -> new AccesInterditException("Refresh token invalide"));

        if (token.isRevoque() || token.getDateExpiration().isBefore(LocalDateTime.now())) {
            throw new AccesInterditException("Refresh token révoqué ou expiré");
        }

        // Rotation : on invalide l'ancien immédiatement
        token.setRevoque(true);
        refreshTokenRepository.save(token);

        return genererEtSauvegarderTokens(token.getUtilisateur());
    }

    @Override
    @Transactional
    public void logout(String refreshTokenValue) {
        RefreshToken token = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(() -> new RessourceNotFoundException("Refresh token introuvable"));

        token.setRevoque(true);
        refreshTokenRepository.save(token);
    }

    private TokensResponseDTO genererEtSauvegarderTokens(Utilisateur utilisateur) {

        String accessToken = jwtService.genererAccessToken(utilisateur.getEmail(), utilisateur.getRole().name());
        String refreshTokenValue = jwtService.genererRefreshToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(refreshTokenValue);
        refreshToken.setDateExpiration(LocalDateTime.now().plusSeconds(refreshTokenExpiration / 1000));
        refreshToken.setRevoque(false);
        refreshToken.setUtilisateur(utilisateur);
        refreshTokenRepository.save(refreshToken);

        return new TokensResponseDTO(accessToken, refreshTokenValue);
    }
}