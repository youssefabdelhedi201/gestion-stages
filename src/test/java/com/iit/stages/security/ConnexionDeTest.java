package com.iit.stages.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.iit.stages.domain.entity.Role;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcBuilderCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Pour les tests qui ne portent pas sur la securite : chaque requete part avec le compte normal de l URL
 * (l enseignant ou l etudiant de l espace, sinon l administrateur). Les refus sont testes dans SecuriteTest.
 */
@TestConfiguration
public class ConnexionDeTest {
    private static final Pattern ENSEIGNANT = Pattern.compile("(?:/encadrant/(\\d+).*|/api/enseignants/(\\d+)/.+)");
    private static final Pattern ETUDIANT = Pattern.compile("(?:/stagiaire/(\\d+).*|/api/etudiants/(\\d+)/stages.*)");

    @Bean
    MockMvcBuilderCustomizer connexionParDefaut() {
        return builder -> builder.defaultRequest(get("/").with(csrf()).with(compteDeLUrl()));
    }

    static UtilisateurConnecte compte(Role role, Long personneId) {
        return new UtilisateurConnecte(role.name().toLowerCase() + "@test.tn", "{noop}inutile", role, personneId);
    }

    private static RequestPostProcessor compteDeLUrl() {
        return requete -> {
            String url = requete.getRequestURI();
            UtilisateurConnecte compte = compte(Role.ADMIN, null);
            Matcher m = ENSEIGNANT.matcher(url);
            if (m.matches()) compte = compte(Role.ENSEIGNANT, id(m));
            m = ETUDIANT.matcher(url);
            if (m.matches()) compte = compte(Role.ETUDIANT, id(m));
            return user(compte).postProcessRequest(requete);
        };
    }

    private static Long id(Matcher m) { return Long.valueOf(m.group(1) != null ? m.group(1) : m.group(2)); }
}
