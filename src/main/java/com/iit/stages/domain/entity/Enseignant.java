package com.iit.stages.domain.entity;

import jakarta.persistence.Entity;

@Entity
public class Enseignant extends Personne {
    private String departement;

    public Enseignant() {}
    public Enseignant(String nom, String prenom, String email, String departement) {
        super(nom, prenom, email);
        this.departement = departement;
    }

    public String getDepartement() { return departement; }
    public void setDepartement(String departement) { this.departement = departement; }
}
