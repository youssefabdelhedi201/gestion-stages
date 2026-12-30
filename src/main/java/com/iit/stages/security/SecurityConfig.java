package com.iit.stages.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iit.stages.domain.entity.Role;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.csrf.CsrfException;

/** Qui a le droit d ouvrir quelle URL. Ces regles s appliquent avant les controleurs. */
@Configuration
public class SecurityConfig {
    private final ObjectMapper json;

    public SecurityConfig(ObjectMapper json) { this.json = json; }

    @Bean
    PasswordEncoder encodeur() { return new BCryptPasswordEncoder(); }

    @Bean
    SecurityFilterChain filtres(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(regles -> regles
                .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                .requestMatchers("/connexion", "/inscription", "/css/**", "/error").permitAll()
                // espace personnel : l id de l URL doit etre celui du compte connecte
                .requestMatchers("/encadrant").hasRole("ENSEIGNANT")
                .requestMatchers("/encadrant/{id}/**", "/api/enseignants/{id}/etudiants",
                        "/api/enseignants/{id}/stages/**", "/api/enseignants/{id}/reunions/**",
                        "/api/enseignants/{id}/etapes/**").access(proprietaire(Role.ENSEIGNANT))
                .requestMatchers("/stagiaire").hasRole("ETUDIANT")
                .requestMatchers("/stagiaire/{id}/**", "/api/etudiants/{id}/stages/**").access(proprietaire(Role.ETUDIANT))
                .requestMatchers("/", "/csr/**", "/api/moi").authenticated()
                .anyRequest().hasRole("ADMIN")); // tout le reste est reserve a l administrateur
        http.formLogin(f -> f.loginPage("/connexion").usernameParameter("email").passwordParameter("motDePasse")
                .defaultSuccessUrl("/", true).failureUrl("/connexion?erreur"));
        http.logout(l -> l.logoutUrl("/deconnexion").logoutSuccessUrl("/connexion?deconnecte"));
        http.exceptionHandling(e -> e.authenticationEntryPoint(this::nonConnecte).accessDeniedHandler(this::refuse));
        // la console H2 (reservee a l administrateur) utilise des cadres et ses propres formulaires
        http.csrf(c -> c.ignoringRequestMatchers("/h2-console/**"));
        http.headers(h -> h.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin));
        return http.build();
    }

    private static AuthorizationManager<RequestAuthorizationContext> proprietaire(Role role) {
        return (connexion, requete) -> new AuthorizationDecision(
                connexion.get().getPrincipal() instanceof UtilisateurConnecte u && u.getRole() == role
                        && String.valueOf(u.getPersonneId()).equals(requete.getVariables().get("id")));
    }

    /** Pas de session : 401 pour l API, page de connexion pour le navigateur. */
    private void nonConnecte(HttpServletRequest req, HttpServletResponse res, AuthenticationException e) throws IOException {
        if (estApi(req)) probleme(res, HttpStatus.UNAUTHORIZED, "Connexion requise");
        else res.sendRedirect(req.getContextPath() + "/connexion");
    }

    /** Connecte mais pas autorise : 403. Un jeton CSRF perime renvoie a la connexion. */
    private void refuse(HttpServletRequest req, HttpServletResponse res, AccessDeniedException e)
            throws IOException, ServletException {
        if (estApi(req)) {
            probleme(res, HttpStatus.FORBIDDEN, "Accès refusé");
        } else if (e instanceof CsrfException) {
            res.sendRedirect(req.getContextPath() + "/connexion");
        } else {
            res.setStatus(HttpStatus.FORBIDDEN.value());
            req.getRequestDispatcher("/acces-refuse").forward(req, res);
        }
    }

    private static boolean estApi(HttpServletRequest req) {
        return req.getRequestURI().startsWith(req.getContextPath() + "/api/");
    }

    private void probleme(HttpServletResponse res, HttpStatus code, String detail) throws IOException {
        res.setStatus(code.value());
        res.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        json.writeValue(res.getWriter(), ProblemDetail.forStatusAndDetail(code, detail));
    }
}
