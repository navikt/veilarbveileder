package no.nav.veilarbveileder.service;

import no.nav.veilarbveileder.domain.NomRessursSokTreff;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@ConditionalOnProperty(name = "app.env.nomSearchEnabled", havingValue = "true")
public class NomRessursSokService {

    private final NomRessursSokClient nomRessursSokClient;

    public NomRessursSokService(NomRessursSokClient nomRessursSokClient) {
        this.nomRessursSokClient = nomRessursSokClient;
    }

    public List<NomRessursSokTreff> search(String soketekst) {
        return nomRessursSokClient.search(soketekst.trim()).stream()
                .map(ressurs -> new NomRessursSokTreff(
                        ressurs.navn(),
                        ressurs.navIdent(),
                        ressurs.enheter()
                ))
                .toList();
    }
}
