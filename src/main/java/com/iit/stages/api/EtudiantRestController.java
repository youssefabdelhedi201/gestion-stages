package com.iit.stages.api;

import com.iit.stages.api.dto.Dtos.*;
import com.iit.stages.domain.service.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/etudiants")
public class EtudiantRestController {
    private final EtudiantService service;

    public EtudiantRestController(EtudiantService service) { this.service = service; }

    @GetMapping
    public List<EtudiantDto> liste() { return service.findAll().stream().map(ApiMapper::toDto).toList(); }

    @GetMapping("/{id}")
    public EtudiantDto un(@PathVariable Long id) { return ApiMapper.toDto(service.findById(id)); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EtudiantDto creer(@Valid @RequestBody EtudiantRequest r) { return ApiMapper.toDto(service.create(ApiMapper.toEntity(r))); }

    @PutMapping("/{id}")
    public EtudiantDto modifier(@PathVariable Long id, @Valid @RequestBody EtudiantRequest r) {
        return ApiMapper.toDto(service.update(id, ApiMapper.toEntity(r)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) { service.delete(id); }

    /** Affectation d un encadrant (enseignantId null = retirer). */
    @PutMapping("/{id}/encadrant")
    public EtudiantDto affecter(@PathVariable Long id, @RequestBody AffectationRequest r) {
        return ApiMapper.toDto(service.affecterEncadrant(id, r.enseignantId()));
    }
}
