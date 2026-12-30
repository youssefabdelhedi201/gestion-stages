package com.iit.stages.domain.entity;

import jakarta.persistence.*;

/** Compte de connexion. Il est lie a un etudiant ou a un enseignant ; l administrateur n est lie a personne. */
@Entity
public class Utilisateur {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    /** Mot de passe hache avec BCrypt, jamais en clair. */
    @Column(nullable = false)
    private String motDePasse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @OneToOne
    @JoinColumn(name = "etudiant_id")
    private Etudiant etudiant;

    @OneToOne
    @JoinColumn(name = "enseignant_id")
    private Enseignant enseignant;

    protected Utilisateur() {}

    private Utilisateur(String email, String motDePasse, Role role) {
        this.email = email; this.motDePasse = motDePasse; this.role = role;
    }

    public static Utilisateur administrateur(String email, String motDePasseHache) {
        return new Utilisateur(email, motDePasseHache, Role.ADMIN);
    }

    public static Utilisateur de(Etudiant e, String motDePasseHache) {
        Utilisateur u = new Utilisateur(e.getEmail(), motDePasseHache, Role.ETUDIANT);
        u.etudiant = e;
        return u;
    }

    public static Utilisateur de(Enseignant e, String motDePasseHache) {
        Utilisateur u = new Utilisateur(e.getEmail(), motDePasseHache, Role.ENSEIGNANT);
        u.enseignant = e;
        return u;
    }

    /** Id de l etudiant ou de l enseignant lie au compte, null pour l administrateur. */
    public Long getPersonneId() {
        if (etudiant != null) return etudiant.getId();
        return enseignant == null ? null : enseignant.getId();
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMotDePasse() { return motDePasse; }
    public Role getRole() { return role; }
}
