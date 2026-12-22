package com.iit.stages.domain.service;

import java.time.LocalDate;

/** Donnees necessaires pour creer ou modifier un stage. */
public record StageData(String sujet, String description, LocalDate dateDebut, LocalDate dateFin,
                        Long etudiantId, Long entrepriseId) {}
