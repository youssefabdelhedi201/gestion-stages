package com.iit.stages.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Observation de l'encadrant, avec une recommandation facultative. */
public class ObservationForm {
    @NotBlank(message = "L'observation est obligatoire")
    @Size(max = 2000, message = "Observation : 2000 caractères maximum")
    private String contenu;
    @Size(max = 2000, message = "Recommandation : 2000 caractères maximum")
    private String recommandation;

    public String getContenu() { return contenu; }
    public void setContenu(String contenu) { this.contenu = contenu; }
    public String getRecommandation() { return recommandation; }
    public void setRecommandation(String recommandation) { this.recommandation = recommandation; }
}
