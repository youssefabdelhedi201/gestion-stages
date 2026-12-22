package com.iit.stages.web.form;

import com.iit.stages.domain.entity.Enseignant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Champs saisis dans le formulaire enseignant. */
public class EnseignantForm {
    @NotBlank(message = "Le nom est obligatoire") @Size(max = 255, message = "255 caractères maximum")
    private String nom;
    @NotBlank(message = "Le prénom est obligatoire") @Size(max = 255, message = "255 caractères maximum")
    private String prenom;
    @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide")
    @Size(max = 255, message = "255 caractères maximum")
    private String email;
    @Size(max = 255, message = "255 caractères maximum")
    private String departement;

    public static EnseignantForm depuis(Enseignant e) {
        EnseignantForm f = new EnseignantForm();
        f.nom = e.getNom(); f.prenom = e.getPrenom(); f.email = e.getEmail(); f.departement = e.getDepartement();
        return f;
    }

    public Enseignant versEntite() { return new Enseignant(nom, prenom, email, departement); }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getDepartement() { return departement; }
    public void setDepartement(String departement) { this.departement = departement; }
}
