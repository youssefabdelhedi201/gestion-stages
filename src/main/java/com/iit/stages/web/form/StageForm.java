package com.iit.stages.web.form;

import com.iit.stages.domain.entity.Stage;
import com.iit.stages.domain.service.StageData;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Champs saisis dans le formulaire stage. */
public class StageForm {
    @NotBlank(message = "Le sujet est obligatoire") @Size(max = 255, message = "255 caractères maximum")
    private String sujet;
    @Size(max = 2000, message = "2000 caractères maximum")
    private String description;
    @NotNull(message = "La date de début est obligatoire") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateDebut;
    @NotNull(message = "La date de fin est obligatoire") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFin;
    @NotNull(message = "Choisissez un étudiant")
    private Long etudiantId;
    @NotNull(message = "Choisissez une entreprise")
    private Long entrepriseId;

    public static StageForm depuis(Stage s) {
        StageForm f = new StageForm();
        f.sujet = s.getSujet(); f.description = s.getDescription();
        f.dateDebut = s.getDateDebut(); f.dateFin = s.getDateFin();
        f.etudiantId = s.getEtudiant().getId(); f.entrepriseId = s.getEntreprise().getId();
        return f;
    }

    public StageData versDonnees() {
        return new StageData(sujet, description, dateDebut, dateFin, etudiantId, entrepriseId);
    }

    public String getSujet() { return sujet; }
    public void setSujet(String sujet) { this.sujet = sujet; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }
    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }
    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }
    public Long getEntrepriseId() { return entrepriseId; }
    public void setEntrepriseId(Long entrepriseId) { this.entrepriseId = entrepriseId; }
}
