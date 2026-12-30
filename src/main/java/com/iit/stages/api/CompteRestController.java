package com.iit.stages.api;

import com.iit.stages.api.dto.Dtos.MoiDto;
import com.iit.stages.security.UtilisateurConnecte;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

/** Dit au client CSR qui est connecte, et lui donne le jeton CSRF a renvoyer a chaque modification. */
@RestController
public class CompteRestController {
    @GetMapping("/api/moi")
    public MoiDto moi(@AuthenticationPrincipal UtilisateurConnecte moi, CsrfToken csrf) {
        return new MoiDto(moi.getUsername(), moi.getRole().name(), moi.getPersonneId(), csrf.getToken());
    }
}
