package com.iit.stages.api;

import com.iit.stages.api.dto.Dtos.*;
import com.iit.stages.domain.service.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class StageRestController {
    private final StageService stages;
    private final SuiviService suivi;
    private final StatistiqueService statistiques;

    public StageRestController(StageService stages, SuiviService suivi, StatistiqueService statistiques) {
        this.stages = stages; this.suivi = suivi; this.statistiques = statistiques;
    }

    @GetMapping("/stages")
    public List<StageDto> liste() { return stages.findAll().stream().map(ApiMapper::toDto).toList(); }

    @GetMapping("/stages/{id}")
    public StageDto un(@PathVariable Long id) { return ApiMapper.toDto(stages.findById(id)); }

    @PostMapping("/stages")
    @ResponseStatus(HttpStatus.CREATED)
    public StageDto creer(@Valid @RequestBody StageRequest r) { return ApiMapper.toDto(stages.create(data(r))); }

    @PutMapping("/stages/{id}")
    public StageDto modifier(@PathVariable Long id, @Valid @RequestBody StageRequest r) {
        return ApiMapper.toDto(stages.update(id, data(r)));
    }

    @DeleteMapping("/stages/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) { stages.delete(id); }

    @GetMapping("/statistiques")
    public Statistiques statistiques() { return statistiques.calculer(); }

    private StageData data(StageRequest r) {
        return new StageData(r.sujet(), r.description(), r.dateDebut(), r.dateFin(), r.etudiantId(), r.entrepriseId());
    }
}
