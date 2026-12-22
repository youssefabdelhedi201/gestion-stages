package com.iit.stages.web.form;

import com.iit.stages.domain.entity.Etudiant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Champs saisis dans le formulaire étudiant. */
public class EtudiantForm {
    @NotBlank(message = "Le matricule est obligatoire") @Size(max = 255, message = "255 caractères maximum")
    private String matricule;
    @NotBlank(message = "Le nom est obligatoire") @Size(max = 255, message = "255 caractères maximum")
    private String nom;
    @NotBlank(message = "Le prénom est obligatoire") @Size(max = 255, message = "255 caractères maximum")
    private String prenom;
    @NotBlank(message = "L'email est obligatoire") @Email(message = "Email invalide")
    @Size(max = 255, message = "255 caractères maximum")
    private String email;
    @Size(max = 255, message = "255 caractères maximum")
    private String filiere;

    public static EtudiantForm depuis(Etudiant e) {
        EtudiantForm f = new EtudiantForm();
        f.matricule = e.getMatricule(); f.nom = e.getNom(); f.prenom = e.getPrenom();
        f.email = e.getEmail(); f.filiere = e.getFiliere();
        return f;
    }

    public Etudiant versEntite() { return new Etudiant(matricule, nom, prenom, email, filiere); }

    public String getMatricule() { return matricule; }
    public void setMatricule(String matricule) { this.matricule = matricule; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFiliere() { return filiere; }
    public void setFiliere(String filiere) { this.filiere = filiere; }
}
