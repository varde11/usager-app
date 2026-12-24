package fr.cours.info.tp.ferroviaire.clients;

import fr.cours.info.tp.ferroviaire.exceptions.GestionException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.openapitools.model.DemandeReservation;
import org.openapitools.model.Erreur;
import org.openapitools.model.Gare;
import org.openapitools.model.Reservation;
import org.openapitools.model.Train;
import org.openapitools.model.Trajet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Appels à l'API REST de l'application gestionnaire. */
@Component
public class GestionClient {
    private final RestClient client;

    @Autowired
    public GestionClient(RestClient.Builder builder, @Value("${gestion.url}") String url) {
        this.client = builder.baseUrl(url).build();
    }

    public Train consulterTrain(String matricule) {
        return appeler(() -> client.get().uri("/train/consulter?matricule={matricule}", matricule)
                .retrieve().body(Train.class));
    }

    public List<Gare> listerGares() {
        return appeler(() -> client.get().uri("/gares")
                .retrieve().body(new ParameterizedTypeReference<List<Gare>>() { }));
    }

    public List<Trajet> rechercherTrajets(String depart, String arrivee, LocalDate date) {
        return appeler(() -> client.get()
                .uri("/trajets?depart={depart}&arrivee={arrivee}&date={date}", depart, arrivee, date)
                .retrieve().body(new ParameterizedTypeReference<List<Trajet>>() { }));
    }

    public Trajet consulterTrajet(Long id) {
        return appeler(() -> client.get().uri("/trajets/{id}", id).retrieve().body(Trajet.class));
    }

    public Reservation reserver(DemandeReservation demande) {
        return appeler(() -> client.post().uri("/reservations").body(demande)
                .retrieve().body(Reservation.class));
    }

    public Reservation consulterReservation(UUID id) {
        return appeler(() -> client.get().uri("/reservations/{id}", id).retrieve().body(Reservation.class));
    }

    public void annulerReservation(UUID id) {
        appeler(() -> client.delete().uri("/reservations/{id}", id).retrieve().toBodilessEntity());
    }

    /** Traduit les erreurs HTTP et réseau en GestionException. */
    private static <T> T appeler(Supplier<T> appel) {
        try {
            return appel.get();
        } catch (RestClientResponseException reponse) {
            throw traduire(reponse);
        } catch (ResourceAccessException panne) {
            throw indisponible(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private static GestionException traduire(RestClientResponseException reponse) {
        HttpStatusCode statut = reponse.getStatusCode();
        if (statut.is4xxClientError()) {
            try {
                Erreur erreur = reponse.getResponseBodyAs(Erreur.class);
                if (erreur != null && erreur.getMessage() != null) {
                    return new GestionException(statut, erreur.getCode(), erreur.getMessage());
                }
            } catch (RuntimeException illisible) {
                return indisponible(HttpStatus.BAD_GATEWAY);
            }
        }
        return indisponible(HttpStatus.BAD_GATEWAY);
    }

    private static GestionException indisponible(HttpStatus statut) {
        return new GestionException(statut, "GESTION_INDISPONIBLE",
                "Le service de réservation est indisponible, réessayez dans quelques instants");
    }
}
