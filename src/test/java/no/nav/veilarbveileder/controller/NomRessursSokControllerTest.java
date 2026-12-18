package no.nav.veilarbveileder.controller;

import no.nav.veilarbveileder.controller.dto.NomRessursSokRequest;
import no.nav.veilarbveileder.service.AuthService;
import no.nav.veilarbveileder.service.NomRessursSokService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class NomRessursSokControllerTest {

    @Test
    void rejectsCallWhenModiaAccessIsDenied() {
        AuthService authService = mock(AuthService.class);
        NomRessursSokService searchService = mock(NomRessursSokService.class);
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN))
                .when(authService).sjekkTilgangTilModia();
        NomRessursSokController controller = new NomRessursSokController(authService, searchService);
        NomRessursSokRequest request = new NomRessursSokRequest("Ada");

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> controller.search(request));
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verifyNoInteractions(searchService);
    }
}
