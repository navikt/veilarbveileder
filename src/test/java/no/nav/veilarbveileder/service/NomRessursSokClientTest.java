package no.nav.veilarbveileder.service;

import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@WireMockTest(httpPort = 8081)
class NomRessursSokClientTest {

    private final NomRessursSokClient client = new NomRessursSokClient("http://localhost:8081", () -> "test-token");

    @Test
    void mapsNameNavIdentAndActiveUnitAffiliations() {
        stubFor(post(urlEqualTo("/graphql"))
                .withHeader("Authorization", equalTo("Bearer test-token"))
                .willReturn(okJson("""
                        {
                          "data": {
                            "searchRessurs": [{
                              "navident": "Z123456",
                              "visningsnavn": "Ada Eksempel",
                              "orgTilknytninger": [
                                {"orgEnhet": {"remedyEnhetId": "0123"}},
                                {"orgEnhet": {"remedyEnhetId": "0456"}},
                                {"orgEnhet": {"remedyEnhetId": "0123"}},
                                {"orgEnhet": {"remedyEnhetId": null}}
                              ]
                            }]
                          }
                        }
                        """)));

        var result = client.search("Ada");

        assertEquals(1, result.size());
        assertEquals("Ada Eksempel", result.getFirst().navn());
        assertEquals("Z123456", result.getFirst().navIdent());
        assertEquals(java.util.List.of("0123", "0456"), result.getFirst().enheter());
        verify(postRequestedFor(urlEqualTo("/graphql"))
                .withRequestBody(matchingJsonPath("$.variables.term", equalTo("Ada")))
                .withRequestBody(matchingJsonPath("$.query", containing("statusSelection: AKTIV")))
                .withRequestBody(matchingJsonPath("$.query", containing("sektorSelection: IKKE_EKSTERN")))
                .withRequestBody(matchingJsonPath("$.query", containing("limit: LIMIT_20"))));
    }

    @Test
    void returnsEmptyListWhenNomHasNoMatches() {
        stubFor(post(urlEqualTo("/graphql"))
                .willReturn(okJson("""
                        {"data": {"searchRessurs": []}}
                        """)));

        assertEquals(java.util.List.of(), client.search("Ingen treff"));
    }

    @Test
    void throwsOnGraphQlErrors() {
        stubFor(post(urlEqualTo("/graphql"))
                .willReturn(okJson("""
                        {"errors": [{"message": "failed"}], "data": null}
                        """)));

        assertThrows(NomRessursSokException.class, () -> client.search("Ada"));
    }

    @Test
    void throwsOnHttpErrors() {
        stubFor(post(urlEqualTo("/graphql")).willReturn(serverError()));

        assertThrows(NomRessursSokException.class, () -> client.search("Ada"));
    }
}
