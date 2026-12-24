package fr.cours.info.tp.ferroviaire.models;

import java.time.OffsetDateTime;

/** Partie d'un trajet effectuée par un usager, de sa gare de départ à sa gare d'arrivée. */
public record Portion(Long trajetId, String train, String gareDepart, Integer quai, OffsetDateTime heureDepart,
        String gareArrivee, OffsetDateTime heureArrivee) {
}
