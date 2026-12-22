package com.iit.stages.api;

import com.iit.stages.api.dto.Dtos.*;
import com.iit.stages.domain.entity.*;

/** Conversion entite <-> DTO : les entites ne sortent jamais du serveur. */
final class ApiMapper {
    private ApiMapper() {}

    static EtudiantDto toDto(Etudiant e) {
        Enseignant enc = e.getEncadrant();
        return new EtudiantDto(e.getId(), e.getMatricule(), e.getNom(), e.getPrenom(), e.getEmail(), e.getFiliere(),
                enc == null ? null : enc.getId(), enc == null ? null : enc.getNomComplet());
    }

    static Etudiant toEntity(EtudiantRequest r) {
        return new Etudiant(r.matricule(), r.nom(), r.prenom(), r.email(), r.filiere());
    }

    static EnseignantDto toDto(Enseignant e) {
        return new EnseignantDto(e.getId(), e.getNom(), e.getPrenom(), e.getEmail(), e.getDepartement());
    }

    static Enseignant toEntity(EnseignantRequest r) {
        return new Enseignant(r.nom(), r.prenom(), r.email(), r.departement());
    }

    static EntrepriseDto toDto(Entreprise e) {
        return new EntrepriseDto(e.getId(), e.getNom(), e.getSecteur(), e.getVille(), e.getEmail(), e.getTelephone());
    }

    static Entreprise toEntity(EntrepriseRequest r) {
        return new Entreprise(r.nom(), r.secteur(), r.ville(), r.email(), r.telephone());
    }

    static StageDto toDto(Stage s) {
        Enseignant enc = s.getEtudiant().getEncadrant();
        return new StageDto(s.getId(), s.getSujet(), s.getDescription(), s.getDateDebut(), s.getDateFin(),
                s.getStatut().name(), s.getEtudiant().getId(), s.getEtudiant().getNomComplet(),
                s.getEntreprise().getId(), s.getEntreprise().getNom(), enc == null ? null : enc.getNomComplet());
    }

    static ReunionDto toDto(Reunion r) {
        return new ReunionDto(r.getId(), r.getDateHeure(), r.getLieu(), r.getOrdreDuJour(), r.getCompteRendu());
    }

    static ObservationDto toDto(Observation o) {
        return new ObservationDto(o.getId(), o.getDate(), o.getContenu(), o.getRecommandation());
    }

    static EtapeDto toDto(EtapeProgression e) {
        return new EtapeDto(e.getId(), e.getTitre(), e.getTravaux(), e.getPourcentage(), e.getDateDeclaration(),
                e.getStatut().name(), e.getCommentaire());
    }

    static LivrableDto toDto(Livrable l) {
        return new LivrableDto(l.getId(), l.getTitre(), l.getLien(), l.getDescription(), l.getDateDepot());
    }
}
