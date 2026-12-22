package com.iit.stages.api;

import com.iit.stages.api.dto.Dtos.*;
import com.iit.stages.domain.service.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/enseignants")
public class EnseignantRestController {
    private final EnseignantService service;

    public EnseignantRestController(EnseignantService service) { this.service = service; }

    @GetMapping
    public List<EnseignantDto> liste() { return service.findAll().stream().map(ApiMapper::toDto).toList(); }

    @GetMapping("/{id}")
    public EnseignantDto un(@PathVariable Long id) { return ApiMapper.toDto(service.findById(id)); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EnseignantDto creer(@Valid @RequestBody EnseignantRequest r) { return ApiMapper.toDto(service.create(ApiMapper.toEntity(r))); }

    @PutMapping("/{id}")
    public EnseignantDto modifier(@PathVariable Long id, @Valid @RequestBody EnseignantRequest r) {
        return ApiMapper.toDto(service.update(id, ApiMapper.toEntity(r)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) { service.delete(id); }
}
