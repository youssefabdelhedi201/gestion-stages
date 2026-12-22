package com.iit.stages.web.form;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Avancement déclaré par l'étudiant. */
public class EtapeForm {
    @NotBlank(message = "Le titre est obligatoire") @Size(max = 255, message = "Titre : 255 caractères maximum")
    private String titre;
    @Size(max = 2000, message = "Travaux : 2000 caractères maximum")
    private String travaux;
    @NotNull(message = "Le pourcentage est obligatoire")
    @Min(value = 0, message = "Le pourcentage doit être entre 0 et 100")
    @Max(value = 100, message = "Le pourcentage doit être entre 0 et 100")
    private Integer pourcentage;

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getTravaux() { return travaux; }
    public void setTravaux(String travaux) { this.travaux = travaux; }
    public Integer getPourcentage() { return pourcentage; }
    public void setPourcentage(Integer pourcentage) { this.pourcentage = pourcentage; }
}
