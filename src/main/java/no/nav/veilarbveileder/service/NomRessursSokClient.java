package no.nav.veilarbveileder.service;

import no.nav.common.json.JsonUtils;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public class NomRessursSokClient {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final String QUERY = """
            query searchRessurser($term: String!) {
              searchRessurs(term: $term, filter: {
                statusSelection: AKTIV,
                sektorSelection: IKKE_EKSTERN,
                limit: LIMIT_20
              }) {
                navident
                visningsnavn
                orgTilknytninger(utvalg: AKTIVE) {
                  orgEnhet {
                    remedyEnhetId
                  }
                }
              }
            }
            """;

    private final String nomApiUrl;
    private final Supplier<String> serviceTokenSupplier;
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public NomRessursSokClient(String nomApiUrl, Supplier<String> serviceTokenSupplier) {
        this.nomApiUrl = nomApiUrl + "/graphql";
        this.serviceTokenSupplier = serviceTokenSupplier;
        this.httpClient = new OkHttpClient.Builder()
                .callTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = JsonUtils.getMapper();
    }

    public List<NomResource> search(String searchText) {
        String token;
        try {
            token = serviceTokenSupplier.get();
        } catch (RuntimeException e) {
            throw new NomRessursSokException("Kunne ikke autentisere søk mot NOM", e);
        }

        GraphQlRequest graphQlRequest = new GraphQlRequest(QUERY, Map.of("term", searchText));
        Request request = new Request.Builder()
                .url(nomApiUrl)
                .header("Authorization", "Bearer " + token)
                .post(RequestBody.create(JsonUtils.toJson(graphQlRequest), JSON))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new NomRessursSokException("NOM returnerte HTTP-feil");
            }
            if (response.body() == null) {
                throw new NomRessursSokException("NOM returnerte tomt svar");
            }

            JsonNode graphQlResponse = parseGraphQlResponse(response.body().string());
            JsonNode errors = graphQlResponse == null ? null : graphQlResponse.get("errors");
            JsonNode data = graphQlResponse == null ? null : graphQlResponse.get("data");
            JsonNode searchResults = data == null ? null : data.get("searchRessurs");
            if (errors != null && !errors.isEmpty() || searchResults == null || !searchResults.isArray()) {
                throw new NomRessursSokException("NOM returnerte GraphQL-feil");
            }
            return searchResults.valueStream()
                    .map(this::toNomResource)
                    .toList();
        } catch (IOException e) {
            throw new NomRessursSokException("NOM kunne ikke nås", e);
        }
    }

    private JsonNode parseGraphQlResponse(String responseBody) {
        try {
            return objectMapper.readTree(responseBody);
        } catch (JacksonException e) {
            throw new NomRessursSokException("Kunne ikke lese svar fra NOM", e);
        }
    }

    private NomResource toNomResource(JsonNode result) {
        JsonNode navidentNode = result.get("navident");
        JsonNode visningsnavnNode = result.get("visningsnavn");
        if (navidentNode == null || !navidentNode.isTextual()
                || visningsnavnNode == null || !visningsnavnNode.isTextual()) {
            throw new NomRessursSokException("NOM returnerte et ugyldig søkeresultat");
        }
        JsonNode orgTilknytninger = result.get("orgTilknytninger");
        List<String> enheter = new ArrayList<>();
        if (orgTilknytninger != null && orgTilknytninger.isArray()) {
            orgTilknytninger.valueStream()
                    .filter(Objects::nonNull)
                    .map(tilknytning -> tilknytning.get("orgEnhet"))
                    .filter(Objects::nonNull)
                    .map(orgEnhet -> orgEnhet.get("remedyEnhetId"))
                    .filter(Objects::nonNull)
                    .filter(JsonNode::isTextual)
                    .map(JsonNode::asString)
                    .filter(id -> !id.isBlank())
                    .distinct()
                    .forEach(enheter::add);
        }
        return new NomResource(visningsnavnNode.asString(), navidentNode.asString(), enheter);
    }

    public record NomResource(String navn, String navIdent, List<String> enheter) {
    }

    public record GraphQlRequest(String query, Map<String, String> variables) {
    }

}
