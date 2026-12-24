package fr.cours.info.tp.ferroviaire.exceptions;

/** Demande de l'usager impossible à satisfaire. */
public class SaisieInvalideException extends RuntimeException {
    public SaisieInvalideException(String message) {
        super(message);
    }
}
