package com.iit.stages.web;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/** Recherche de texte dans les listes : ignore la casse et les accents. */
final class Recherche {
    private Recherche() {}

    /** Vrai si chaque mot de la recherche apparaît dans au moins un champ. Une recherche vide accepte tout. */
    static boolean correspond(String recherche, String... champs) {
        String texte = Arrays.stream(champs).filter(Objects::nonNull)
                .map(Recherche::simplifier).collect(Collectors.joining("\n"));
        return Arrays.stream(simplifier(recherche).split("\\s+")).allMatch(texte::contains);
    }

    /** "Réseaux" devient "reseaux" : NFD sépare la lettre de son accent, puis on retire l'accent. */
    private static String simplifier(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).strip();
    }
}
