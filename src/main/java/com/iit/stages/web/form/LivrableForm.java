package com.iit.stages.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Lien d'un livrable déposé par l'étudiant. */
public class LivrableForm {
    @NotBlank(message = "Le titre est obligatoire") @Size(max = 255, message = "Titre : 255 caractères maximum")
    private String titre;
    @NotBlank(message = "Le lien est obligatoire") @Size(max = 1000, message = "Lien : 1000 caractères maximum")
    private String lien;
    @Size(max = 2000, message = "Description : 2000 caractères maximum")
    private String description;

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getLien() { return lien; }
    public void setLien(String lien) { this.lien = lien; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
