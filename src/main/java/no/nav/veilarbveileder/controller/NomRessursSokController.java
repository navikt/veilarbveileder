package no.nav.veilarbveileder.controller;

import jakarta.validation.Valid;
import no.nav.veilarbveileder.controller.dto.NomRessursSokRequest;
import no.nav.veilarbveileder.domain.NomRessursSokTreff;
import no.nav.veilarbveileder.service.AuthService;
import no.nav.veilarbveileder.service.NomRessursSokException;
import no.nav.veilarbveileder.service.NomRessursSokService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/veileder")
@ConditionalOnProperty(name = "app.env.nomSearchEnabled", havingValue = "true")
public class NomRessursSokController {

    private final AuthService authService;
    private final NomRessursSokService nomRessursSokService;

    public NomRessursSokController(AuthService authService, NomRessursSokService nomRessursSokService) {
        this.authService = authService;
        this.nomRessursSokService = nomRessursSokService;
    }

    @PostMapping("/sok")
    public List<NomRessursSokTreff> search(@Valid @RequestBody NomRessursSokRequest request) {
        authService.sjekkTilgangTilModia();
        try {
            return nomRessursSokService.search(request.soketekst());
        } catch (NomRessursSokException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Søk mot NOM feilet");
        }
    }
}
