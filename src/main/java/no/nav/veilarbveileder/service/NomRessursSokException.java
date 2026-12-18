package no.nav.veilarbveileder.service;

public class NomRessursSokException extends RuntimeException {
    public NomRessursSokException(String message) {
        super(message);
    }

    public NomRessursSokException(String message, Throwable cause) {
        super(message, cause);
    }
}
