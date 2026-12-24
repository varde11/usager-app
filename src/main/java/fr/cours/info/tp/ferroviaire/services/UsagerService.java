package fr.cours.info.tp.ferroviaire.services;

import fr.cours.info.tp.ferroviaire.clients.GestionClient;
import fr.cours.info.tp.ferroviaire.exceptions.SaisieInvalideException;
import fr.cours.info.tp.ferroviaire.models.Portion;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.openapitools.model.DemandeReservation;
import org.openapitools.model.Etape;
import org.openapitools.model.Gare;
import org.openapitools.model.Reservation;
import org.openapitools.model.Train;
import org.openapitools.model.Trajet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** Aide les usagers à choisir un trajet et à suivre leur réservation. */
@Service
public class UsagerService {
    private final GestionClient gestion;

    @Autowired
    public UsagerService(GestionClient gestion) {
        this.gestion = gestion;
    }

    public Train consulterTrain(String matricule) {
        return gestion.consulterTrain(matricule);
    }

    public List<Gare> listerGares() {
        return gestion.listerGares();
    }

    /** Cherche les trajets qui ne sont pas encore partis. */
    public List<Trajet> rechercher(String depart, String arrivee, LocalDate date) {
        if (depart.equals(arrivee)) {
            throw new SaisieInvalideException("Choisissez deux gares différentes");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new SaisieInvalideException("La date est déjà passée");
        }
        OffsetDateTime maintenant = OffsetDateTime.now();
        return gestion.rechercherTrajets(depart, arrivee, date).stream()
                .filter(trajet -> trajet.getHeureDepart().isAfter(maintenant)).toList();
    }

    /** Retrouve les horaires d'une partie de trajet, avant réservation. */
    public Portion decrirePortion(Long trajetId, String gareDepart, String gareArrivee) {
        Trajet trajet = gestion.consulterTrajet(trajetId);
        Etape depart = etape(trajet, gareDepart);
        Etape arrivee = etape(trajet, gareArrivee);
        if (depart.getOrdre() >= arrivee.getOrdre()) {
            throw new SaisieInvalideException("Le trajet ne va pas dans ce sens");
        }
        return new Portion(trajetId, trajet.getTypeTrain() + " " + trajet.getMatriculeTrain(),
                gareDepart, depart.getQuai(), depart.getHeureDepart(), gareArrivee, arrivee.getHeureArrivee());
    }

    public Reservation reserver(DemandeReservation demande) {
        return gestion.reserver(demande);
    }

    public Reservation consulterReservation(UUID id) {
        return gestion.consulterReservation(id);
    }

    public void annuler(UUID id) {
        gestion.annulerReservation(id);
    }

    private static Etape etape(Trajet trajet, String gare) {
        return trajet.getEtapes().stream().filter(etape -> etape.getGare().equals(gare)).findFirst()
                .orElseThrow(() -> new SaisieInvalideException("Le trajet ne passe pas par la gare " + gare));
    }
}
