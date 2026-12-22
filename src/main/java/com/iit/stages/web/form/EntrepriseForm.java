package com.iit.stages.web.form;

import com.iit.stages.domain.entity.Entreprise;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Champs saisis dans le formulaire entreprise. */
public class EntrepriseForm {
    @NotBlank(message = "Le nom est obligatoire") @Size(max = 255, message = "255 caractères maximum")
    private String nom;
    @Size(max = 255, message = "255 caractères maximum")
    private String secteur;
    @Size(max = 255, message = "255 caractères maximum")
    private String ville;
    @Email(message = "Email invalide") @Size(max = 255, message = "255 caractères maximum")
    private String email;
    @Size(max = 255, message = "255 caractères maximum")
    private String telephone;

    public static EntrepriseForm depuis(Entreprise e) {
        EntrepriseForm f = new EntrepriseForm();
        f.nom = e.getNom(); f.secteur = e.getSecteur(); f.ville = e.getVille();
        f.email = e.getEmail(); f.telephone = e.getTelephone();
        return f;
    }

    public Entreprise versEntite() { return new Entreprise(nom, secteur, ville, email, telephone); }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getSecteur() { return secteur; }
    public void setSecteur(String secteur) { this.secteur = secteur; }
    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
}
