package com.iit.stages.api;

import com.iit.stages.api.dto.Dtos.SuiviDto;
import com.iit.stages.domain.entity.Stage;
import com.iit.stages.domain.service.SuiviService;

/** Regroupe tout le suivi d'un stage dans une seule reponse JSON. */
final class SuiviAssembler {
    private SuiviAssembler() {}

    static SuiviDto assembler(Stage stage, SuiviService suivi) {
        Long id = stage.getId();
        return new SuiviDto(ApiMapper.toDto(stage), suivi.avancement(id),
                suivi.reunions(id).stream().map(ApiMapper::toDto).toList(),
                suivi.observations(id).stream().map(ApiMapper::toDto).toList(),
                suivi.etapes(id).stream().map(ApiMapper::toDto).toList(),
                suivi.livrables(id).stream().map(ApiMapper::toDto).toList());
    }
}
