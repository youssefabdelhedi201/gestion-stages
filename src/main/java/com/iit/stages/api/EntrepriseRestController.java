package com.iit.stages.api;

import com.iit.stages.api.dto.Dtos.*;
import com.iit.stages.domain.service.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/entreprises")
public class EntrepriseRestController {
    private final EntrepriseService service;

    public EntrepriseRestController(EntrepriseService service) { this.service = service; }

    @GetMapping
    public List<EntrepriseDto> liste() { return service.findAll().stream().map(ApiMapper::toDto).toList(); }

    @GetMapping("/{id}")
    public EntrepriseDto un(@PathVariable Long id) { return ApiMapper.toDto(service.findById(id)); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EntrepriseDto creer(@Valid @RequestBody EntrepriseRequest r) { return ApiMapper.toDto(service.create(ApiMapper.toEntity(r))); }

    @PutMapping("/{id}")
    public EntrepriseDto modifier(@PathVariable Long id, @Valid @RequestBody EntrepriseRequest r) {
        return ApiMapper.toDto(service.update(id, ApiMapper.toEntity(r)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) { service.delete(id); }
}
