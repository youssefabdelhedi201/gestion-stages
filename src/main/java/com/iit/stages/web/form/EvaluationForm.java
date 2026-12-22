package com.iit.stages.web.form;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Validation ou refus d'une étape déclarée. */
public class EvaluationForm {
    @NotNull(message = "Choisissez Valider ou Refuser")
    private Boolean valider;
    @Size(max = 255, message = "Commentaire : 255 caractères maximum")
    private String commentaire;

    public Boolean getValider() { return valider; }
    public void setValider(Boolean valider) { this.valider = valider; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
}
