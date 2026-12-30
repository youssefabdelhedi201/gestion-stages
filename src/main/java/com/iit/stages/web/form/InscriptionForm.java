package com.iit.stages.web.form;

import jakarta.validation.constraints.*;

/** Champs saisis a l inscription. Le role n en fait pas partie : il vient de l email. */
public class InscriptionForm {
    @NotBlank(message = "L’email est obligatoire") @Email(message = "Email invalide")
    private String email;
    @NotNull(message = "Le mot de passe est obligatoire")
    @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères")
    private String motDePasse;
    private String confirmation;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
    public String getConfirmation() { return confirmation; }
    public void setConfirmation(String confirmation) { this.confirmation = confirmation; }
}
