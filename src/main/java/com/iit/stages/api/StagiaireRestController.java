package com.iit.stages.api;

import com.iit.stages.api.dto.Dtos.*;
import com.iit.stages.domain.service.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Espace de l'etudiant stagiaire. */
@RestController
@RequestMapping("/api/etudiants/{etudiantId}/stages")
public class StagiaireRestController {
    private final StageService stages;
    private final SuiviService suivi;

    public StagiaireRestController(StageService stages, SuiviService suivi) {
        this.stages = stages; this.suivi = suivi;
    }

    @GetMapping
    public List<StageDto> mesStages(@PathVariable Long etudiantId) {
        return stages.findByEtudiant(etudiantId).stream().map(ApiMapper::toDto).toList();
    }

    @GetMapping("/{stageId}")
    public SuiviDto suivi(@PathVariable Long etudiantId, @PathVariable Long stageId) {
        return SuiviAssembler.assembler(suivi.stageDe(etudiantId, stageId), suivi);
    }

    @PostMapping("/{stageId}/etapes")
    @ResponseStatus(HttpStatus.CREATED)
    public EtapeDto declarer(@PathVariable Long etudiantId, @PathVariable Long stageId,
                             @Valid @RequestBody EtapeRequest r) {
        return ApiMapper.toDto(suivi.declarerAvancement(etudiantId, stageId, r.titre(), r.travaux(), r.pourcentage()));
    }

    @PostMapping("/{stageId}/livrables")
    @ResponseStatus(HttpStatus.CREATED)
    public LivrableDto deposer(@PathVariable Long etudiantId, @PathVariable Long stageId,
                               @Valid @RequestBody LivrableRequest r) {
        return ApiMapper.toDto(suivi.deposerLivrable(etudiantId, stageId, r.titre(), r.lien(), r.description()));
    }
}
