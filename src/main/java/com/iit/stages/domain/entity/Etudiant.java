package com.iit.stages.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

@Entity
public class Etudiant extends Personne {
    @NotBlank
    @Column(nullable = false, unique = true)
    private String matricule;

    private String filiere;

    /** Enseignant affecte a l'etudiant (null tant que l'admin n'a rien affecte). */
    @ManyToOne
    @JoinColumn(name = "encadrant_id")
    private Enseignant encadrant;

    public Etudiant() {}
    public Etudiant(String matricule, String nom, String prenom, String email, String filiere) {
        super(nom, prenom, email);
        this.matricule = matricule; this.filiere = filiere;
    }

    public String getMatricule() { return matricule; }
    public void setMatricule(String matricule) { this.matricule = matricule; }
    public String getFiliere() { return filiere; }
    public void setFiliere(String filiere) { this.filiere = filiere; }
    public Enseignant getEncadrant() { return encadrant; }
    public void setEncadrant(Enseignant encadrant) { this.encadrant = encadrant; }
}
