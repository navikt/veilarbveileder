package no.nav.veilarbveileder.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NomRessursSokRequest(
        @NotBlank
        @Size(min = 2, max = 100)
        @Pattern(regexp = "^[^\\p{Cntrl}]+$")
        String soketekst
) {
}
