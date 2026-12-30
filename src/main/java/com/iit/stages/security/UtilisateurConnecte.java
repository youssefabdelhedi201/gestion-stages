package com.iit.stages.security;

import com.iit.stages.domain.entity.Role;
import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

/** Compte garde en session apres la connexion : le role et l id de la personne liee. */
public class UtilisateurConnecte extends User {
    private final Role role;
    private final Long personneId;

    public UtilisateurConnecte(String email, String motDePasseHache, Role role, Long personneId) {
        super(email, motDePasseHache, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        this.role = role; this.personneId = personneId;
    }

    public Role getRole() { return role; }
    public Long getPersonneId() { return personneId; }
}
