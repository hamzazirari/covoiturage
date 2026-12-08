package com.croise.covoiturage.service.impl;

import com.croise.covoiturage.dto.InscriptionConducteurRequestDTO;
import com.croise.covoiturage.dto.InscriptionPassagerRequestDTO;
import com.croise.covoiturage.dto.UtilisateurResponseDTO;
import com.croise.covoiturage.entity.Conducteur;
import com.croise.covoiturage.entity.Passager;
import com.croise.covoiturage.entity.Utilisateur;
import com.croise.covoiturage.enums.Role;
import com.croise.covoiturage.exception.RegleMetierException;
import com.croise.covoiturage.repository.ConducteurRepository;
import com.croise.covoiturage.repository.PassagerRepository;
import com.croise.covoiturage.repository.UtilisateurRepository;
import com.croise.covoiturage.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UtilisateurRepository utilisateurRepository;
    private final ConducteurRepository conducteurRepository;
    private final PassagerRepository passagerRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UtilisateurResponseDTO inscrireConducteur(InscriptionConducteurRequestDTO dto) {

        if (utilisateurRepository.existsByEmail(dto.email())) {
            log.warn("Tentative d'inscription avec un email déjà utilisé : {}", dto.email());
            throw new RegleMetierException("Cet email est déjà utilisé : " + dto.email());
        }

        if (conducteurRepository.existsByEmail(dto.email())) {
            throw new RegleMetierException("Cet email est déjà utilisé : " + dto.email());
        }

        if (conducteurRepository.existsByNumeroPermis(dto.numeroPermis())) {
            throw new RegleMetierException("Ce numéro de permis est déjà utilisé : " + dto.numeroPermis());
        }

        // 1. Créer le profil métier Conducteur
        Conducteur conducteur = new Conducteur();
        conducteur.setNom(dto.nom());
        conducteur.setPrenom(dto.prenom());
        conducteur.setEmail(dto.email());
        conducteur.setTelephone(dto.telephone());
        conducteur.setNumeroPermis(dto.numeroPermis());
        Conducteur conducteurSauvegarde = conducteurRepository.save(conducteur);

        // 2. Créer le compte Utilisateur lié, avec le mot de passe HACHÉ
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setEmail(dto.email());
        utilisateur.setMotDePasse(passwordEncoder.encode(dto.motDePasse()));   // jamais en clair
        utilisateur.setRole(Role.CONDUCTEUR);                                   // jamais choisi par le client
        utilisateur.setConducteur(conducteurSauvegarde);
        Utilisateur utilisateurSauvegarde = utilisateurRepository.save(utilisateur);

        log.info("Nouveau compte conducteur créé avec l'id {}", utilisateurSauvegarde.getId());

        return new UtilisateurResponseDTO(
                utilisateurSauvegarde.getId(),
                utilisateurSauvegarde.getEmail(),
                utilisateurSauvegarde.getRole(),
                conducteurSauvegarde.getId()
        );
    }

    @Override
    @Transactional
    public UtilisateurResponseDTO inscrirePassager(InscriptionPassagerRequestDTO dto) {

        if (utilisateurRepository.existsByEmail(dto.email())) {
            log.warn("Tentative d'inscription avec un email déjà utilisé : {}", dto.email());
            throw new RegleMetierException("Cet email est déjà utilisé : " + dto.email());
        }

        if (passagerRepository.existsByEmail(dto.email())) {
            throw new RegleMetierException("Cet email est déjà utilisé : " + dto.email());
        }

        Passager passager = new Passager();
        passager.setNom(dto.nom());
        passager.setPrenom(dto.prenom());
        passager.setEmail(dto.email());
        passager.setTelephone(dto.telephone());
        Passager passagerSauvegarde = passagerRepository.save(passager);

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setEmail(dto.email());
        utilisateur.setMotDePasse(passwordEncoder.encode(dto.motDePasse()));
        utilisateur.setRole(Role.PASSAGER);
        utilisateur.setPassager(passagerSauvegarde);
        Utilisateur utilisateurSauvegarde = utilisateurRepository.save(utilisateur);

        log.info("Nouveau compte passager créé avec l'id {}", utilisateurSauvegarde.getId());

        return new UtilisateurResponseDTO(
                utilisateurSauvegarde.getId(),
                utilisateurSauvegarde.getEmail(),
                utilisateurSauvegarde.getRole(),
                passagerSauvegarde.getId()
        );
    }
}