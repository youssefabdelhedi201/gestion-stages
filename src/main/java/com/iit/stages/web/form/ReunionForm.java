package com.iit.stages.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

/** Planification ou modification d'une réunion. */
public class ReunionForm {
    @NotNull(message = "La date et l'heure sont obligatoires") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dateHeure;
    @Size(max = 255, message = "Lieu : 255 caractères maximum")
    private String lieu;
    @NotBlank(message = "L'ordre du jour est obligatoire")
    @Size(max = 255, message = "Ordre du jour : 255 caractères maximum")
    private String ordreDuJour;
    @Size(max = 2000, message = "Compte rendu : 2000 caractères maximum")
    private String compteRendu;

    public LocalDateTime getDateHeure() { return dateHeure; }
    public void setDateHeure(LocalDateTime dateHeure) { this.dateHeure = dateHeure; }
    public String getLieu() { return lieu; }
    public void setLieu(String lieu) { this.lieu = lieu; }
    public String getOrdreDuJour() { return ordreDuJour; }
    public void setOrdreDuJour(String ordreDuJour) { this.ordreDuJour = ordreDuJour; }
    public String getCompteRendu() { return compteRendu; }
    public void setCompteRendu(String compteRendu) { this.compteRendu = compteRendu; }
}
