package fr.cours.info.tp.ferroviaire.exceptions;

import org.springframework.http.HttpStatusCode;

/** Refus ou indisponibilité de l'application gestionnaire. */
public class GestionException extends RuntimeException {
    private final HttpStatusCode statut;
    private final String code;

    public GestionException(HttpStatusCode statut, String code, String message) {
        super(message);
        this.statut = statut;
        this.code = code;
    }

    public HttpStatusCode getStatut() {
        return statut;
    }

    public String getCode() {
        return code;
    }
}
