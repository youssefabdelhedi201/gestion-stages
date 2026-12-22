package com.iit.stages.api;

import com.iit.stages.api.dto.Dtos.*;
import com.iit.stages.domain.service.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Espace de l'enseignant encadrant. */
@RestController
@RequestMapping("/api/enseignants/{enseignantId}")
public class EncadrantRestController {
    private final EtudiantService etudiants;
    private final StageService stages;
    private final SuiviService suivi;

    public EncadrantRestController(EtudiantService etudiants, StageService stages, SuiviService suivi) {
        this.etudiants = etudiants; this.stages = stages; this.suivi = suivi;
    }

    @GetMapping("/etudiants")
    public List<EtudiantDto> etudiants(@PathVariable Long enseignantId) {
        return etudiants.findByEncadrant(enseignantId).stream().map(ApiMapper::toDto).toList();
    }

    @GetMapping("/stages")
    public List<StageDto> stages(@PathVariable Long enseignantId) {
        return stages.findByEncadrant(enseignantId).stream().map(ApiMapper::toDto).toList();
    }

    @GetMapping("/stages/{stageId}")
    public SuiviDto suivi(@PathVariable Long enseignantId, @PathVariable Long stageId) {
        return SuiviAssembler.assembler(suivi.stageEncadre(enseignantId, stageId), suivi);
    }

    @PostMapping("/stages/{stageId}/reunions")
    @ResponseStatus(HttpStatus.CREATED)
    public ReunionDto planifier(@PathVariable Long enseignantId, @PathVariable Long stageId,
                                @Valid @RequestBody ReunionRequest r) {
        return ApiMapper.toDto(suivi.planifierReunion(enseignantId, stageId, r.dateHeure(), r.lieu(), r.ordreDuJour()));
    }

    @PutMapping("/reunions/{reunionId}")
    public ReunionDto modifier(@PathVariable Long enseignantId, @PathVariable Long reunionId,
                               @Valid @RequestBody ReunionRequest r) {
        return ApiMapper.toDto(suivi.modifierReunion(enseignantId, reunionId, r.dateHeure(), r.lieu(),
                r.ordreDuJour(), r.compteRendu()));
    }

    @DeleteMapping("/reunions/{reunionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long enseignantId, @PathVariable Long reunionId) {
        suivi.supprimerReunion(enseignantId, reunionId);
    }

    @PostMapping("/stages/{stageId}/observations")
    @ResponseStatus(HttpStatus.CREATED)
    public ObservationDto observer(@PathVariable Long enseignantId, @PathVariable Long stageId,
                                   @Valid @RequestBody ObservationRequest r) {
        return ApiMapper.toDto(suivi.ajouterObservation(enseignantId, stageId, r.contenu(), r.recommandation()));
    }

    @PutMapping("/etapes/{etapeId}")
    public EtapeDto evaluer(@PathVariable Long enseignantId, @PathVariable Long etapeId,
                            @Valid @RequestBody EvaluationRequest r) {
        return ApiMapper.toDto(suivi.evaluerEtape(enseignantId, etapeId, r.valider(), r.commentaire()));
    }
}
