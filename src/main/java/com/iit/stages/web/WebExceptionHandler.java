package com.iit.stages.web;

import com.iit.stages.domain.exception.AccesRefuseException;
import com.iit.stages.domain.exception.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

/** Page d'erreur lisible pour les pages SSR (l'API REST a son propre gestionnaire). */
@ControllerAdvice(basePackages = "com.iit.stages.web")
public class WebExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    ModelAndView introuvable(NotFoundException e) { return page(HttpStatus.NOT_FOUND, "Page introuvable", e); }

    @ExceptionHandler(AccesRefuseException.class)
    ModelAndView interdit(AccesRefuseException e) { return page(HttpStatus.FORBIDDEN, "Accès refusé", e); }

    private ModelAndView page(HttpStatus statut, String titre, RuntimeException e) {
        ModelAndView vue = new ModelAndView("erreur", statut);
        vue.addObject("titre", titre);
        vue.addObject("message", e.getMessage());
        return vue;
    }
}
