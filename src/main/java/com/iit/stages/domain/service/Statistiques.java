package com.iit.stages.domain.service;

import java.util.Map;

public record Statistiques(long totalStages, Map<String, Long> parStatut, Map<String, Long> parEntreprise,
                           Map<String, Long> parEncadrant, long etudiantsSansEncadrant, long etapesEnAttente) {}
