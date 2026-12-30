package com.iit.stages.api.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Tous les DTO de l'API. "Request" = ce que le client envoie, "Dto" = ce que le serveur renvoie. */
public final class Dtos {
    private Dtos() {}

    /** Compte connecte. personneId = id de l'etudiant ou de l'enseignant, null pour l'administrateur. */
    public record MoiDto(String email, String role, Long personneId, String csrf) {}

    public record EtudiantRequest(@NotBlank @Size(max = 255) String matricule, @NotBlank @Size(max = 255) String nom, @NotBlank @Size(max = 255) String prenom,
                                  @NotBlank @Email @Size(max = 255) String email, @Size(max = 255) String filiere) {}
    public record EtudiantDto(Long id, String matricule, String nom, String prenom, String email, String filiere,
                              Long encadrantId, String encadrant) {}
    public record AffectationRequest(Long enseignantId) {}

    public record EnseignantRequest(@NotBlank @Size(max = 255) String nom, @NotBlank @Size(max = 255) String prenom, @NotBlank @Email @Size(max = 255) String email,
                                    @Size(max = 255) String departement) {}
    public record EnseignantDto(Long id, String nom, String prenom, String email, String departement) {}

    public record EntrepriseRequest(@NotBlank @Size(max = 255) String nom, @Size(max = 255) String secteur, @Size(max = 255) String ville, @Email @Size(max = 255) String email,
                                    @Size(max = 255) String telephone) {}
    public record EntrepriseDto(Long id, String nom, String secteur, String ville, String email, String telephone) {}

    public record StageRequest(@NotBlank @Size(max = 255) String sujet, @Size(max = 2000) String description,
                               @NotNull LocalDate dateDebut, @NotNull LocalDate dateFin,
                               @NotNull Long etudiantId, @NotNull Long entrepriseId) {}
    public record StageDto(Long id, String sujet, String description, LocalDate dateDebut, LocalDate dateFin,
                           String statut, Long etudiantId, String etudiant, Long entrepriseId, String entreprise,
                           String encadrant) {}

    public record ReunionRequest(@NotNull LocalDateTime dateHeure, @Size(max = 255) String lieu, @NotBlank @Size(max = 255) String ordreDuJour,
                                 @Size(max = 2000) String compteRendu) {}
    public record ReunionDto(Long id, LocalDateTime dateHeure, String lieu, String ordreDuJour, String compteRendu) {}

    public record ObservationRequest(@NotBlank @Size(max = 2000) String contenu,
                                     @Size(max = 2000) String recommandation) {}
    public record ObservationDto(Long id, LocalDate date, String contenu, String recommandation) {}

    public record EtapeRequest(@NotBlank @Size(max = 255) String titre, @Size(max = 2000) String travaux,
                               @NotNull @Min(0) @Max(100) Integer pourcentage) {}
    public record EvaluationRequest(@NotNull Boolean valider, @Size(max = 255) String commentaire) {}
    public record EtapeDto(Long id, String titre, String travaux, int pourcentage, LocalDate dateDeclaration,
                           String statut, String commentaire) {}

    public record LivrableRequest(@NotBlank @Size(max = 255) String titre, @NotBlank @Size(max = 1000) String lien,
                                  @Size(max = 2000) String description) {}
    public record LivrableDto(Long id, String titre, String lien, String description, LocalDate dateDepot) {}

    public record SuiviDto(StageDto stage, int avancement, List<ReunionDto> reunions,
                           List<ObservationDto> observations, List<EtapeDto> etapes, List<LivrableDto> livrables) {}
}
