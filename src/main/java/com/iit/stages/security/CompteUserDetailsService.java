package com.iit.stages.security;

import com.iit.stages.domain.service.CompteService;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

/** Pont entre Spring Security et notre table Utilisateur : appele a chaque connexion. */
@Service
public class CompteUserDetailsService implements UserDetailsService {
    private final CompteService comptes;

    public CompteUserDetailsService(CompteService comptes) { this.comptes = comptes; }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return comptes.findByEmail(email)
                .map(u -> new UtilisateurConnecte(u.getEmail(), u.getMotDePasse(), u.getRole(), u.getPersonneId()))
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable"));
    }
}
