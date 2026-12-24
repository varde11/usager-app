package fr.cours.info.tp.ferroviaire;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.cours.info.tp.ferroviaire.clients.GestionClient;
import fr.cours.info.tp.ferroviaire.exceptions.GestionException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openapitools.model.Etape;
import org.openapitools.model.Gare;
import org.openapitools.model.PositionPlace;
import org.openapitools.model.Reservation;
import org.openapitools.model.Train;
import org.openapitools.model.Trajet;
import org.openapitools.model.TypeTrain;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Pages de l'usager, avec une application gestionnaire simulée. */
@SpringBootTest
@AutoConfigureMockMvc
class UsagerWebTest {
    private static final LocalDate DEMAIN = LocalDate.now().plusDays(1);
    private static final OffsetDateTime HUIT_HEURES = DEMAIN.atTime(8, 0).atOffset(ZoneOffset.ofHours(1));

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private GestionClient gestion;

    @BeforeEach
    void preparer() {
        when(gestion.listerGares()).thenReturn(
                List.of(new Gare().nom("Laval").nombreQuais(1), new Gare().nom("Rennes").nombreQuais(6)));
        when(gestion.consulterTrajet(1L)).thenReturn(trajet(HUIT_HEURES, 5));
    }

    @Test
    void accueil() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(containsString("Rennes")));
    }

    @Test
    void recherche_sans_les_trains_deja_partis() throws Exception {
        when(gestion.rechercherTrajets("Rennes", "Laval", DEMAIN)).thenReturn(List.of(
                trajet(HUIT_HEURES, 5), trajet(HUIT_HEURES.plusMinutes(5), 0),
                trajet(OffsetDateTime.now().minusMinutes(1), 77)));
        rechercher("Rennes", "Laval", DEMAIN)
                .andExpect(content().string(containsString("08:00")))
                .andExpect(content().string(containsString("Complet")))
                .andExpect(content().string(not(containsString("77"))));
    }

    @Test
    void recherche_incoherente() throws Exception {
        rechercher("Rennes", "Rennes", DEMAIN)
                .andExpect(content().string(containsString("deux gares différentes")));
        rechercher("Rennes", "Laval", LocalDate.now().minusDays(1))
                .andExpect(content().string(containsString("déjà passée")));
        mvc.perform(get("/trajets")).andExpect(status().isBadRequest());
    }

    @Test
    void reserver_puis_annuler() throws Exception {
        UUID id = UUID.randomUUID();
        Reservation reservation = new Reservation().id(id).trajetId(1L).nomUsager("Camille").matriculeTrain("TER-1")
                .gareDepart("Rennes").quaiDepart(2).heureDepart(HUIT_HEURES).gareArrivee("Laval")
                .heureArrivee(HUIT_HEURES.plusMinutes(28)).numeroWagon(1).numeroPlace(4)
                .position(PositionPlace.FENETRE);
        when(gestion.reserver(any())).thenReturn(reservation);
        when(gestion.consulterReservation(id)).thenReturn(reservation);

        mvc.perform(get("/reservations/saisie").param("trajetId", "1").param("depart", "Rennes")
                .param("arrivee", "Laval")).andExpect(status().isOk())
                .andExpect(content().string(containsString("à 08:28")));
        reserver("Camille").andExpect(redirectedUrl("/reservations/" + id));
        mvc.perform(get("/reservations").param("id", id.toString())).andExpect(redirectedUrl("/reservations/" + id));
        mvc.perform(get("/reservations/" + id)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Wagon 1, place 4, côté fenêtre")));
        mvc.perform(post("/reservations/" + id + "/annuler")).andExpect(redirectedUrl("/"));
        verify(gestion).annulerReservation(id);
    }

    @Test
    void reservation_refusee_reaffiche_le_formulaire() throws Exception {
        reserver("").andExpect(status().isOk()).andExpect(content().string(containsString("Indiquez votre nom")));
        when(gestion.reserver(any()))
                .thenThrow(new GestionException(HttpStatus.CONFLICT, "PLUS_DE_PLACE", "Plus aucune place"));
        reserver("Camille").andExpect(status().isOk())
                .andExpect(content().string(containsString("Plus aucune place")))
                .andExpect(content().string(containsString("value=\"Camille\"")));
    }

    @Test
    void portion_a_contresens() throws Exception {
        mvc.perform(get("/reservations/saisie").param("trajetId", "1").param("depart", "Laval")
                .param("arrivee", "Rennes")).andExpect(status().isBadRequest());
    }

    @Test
    void consulter_train() throws Exception {
        when(gestion.consulterTrain("8921")).thenReturn(new Train("8921", List.of()));
        mvc.perform(get("/train").param("matricule", "8921")).andExpect(status().isOk())
                .andExpect(jsonPath("$.matricule").value("8921"));
    }

    @Test
    void gestion_arretee() throws Exception {
        GestionException panne =
                new GestionException(HttpStatus.SERVICE_UNAVAILABLE, "GESTION_INDISPONIBLE", "Service indisponible");
        when(gestion.listerGares()).thenThrow(panne);
        when(gestion.consulterTrain("8921")).thenThrow(panne);
        mvc.perform(get("/")).andExpect(status().isServiceUnavailable())
                .andExpect(content().string(containsString("Service indisponible")));
        mvc.perform(get("/train").param("matricule", "8921")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("GESTION_INDISPONIBLE"));
    }

    private ResultActions rechercher(String depart, String arrivee,
            LocalDate date) throws Exception {
        return mvc.perform(get("/trajets").param("depart", depart).param("arrivee", arrivee)
                .param("date", date.toString())).andExpect(status().isOk());
    }

    private ResultActions reserver(String nom) throws Exception {
        return mvc.perform(post("/reservations").param("trajetId", "1").param("gareDepart", "Rennes")
                .param("gareArrivee", "Laval").param("nomUsager", nom).param("positionSouhaitee", ""));
    }

    private static Trajet trajet(OffsetDateTime depart, int places) {
        return new Trajet().id(1L).matriculeTrain("TER-1").typeTrain(TypeTrain.TER).gareDepart("Rennes")
                .quaiDepart(2).heureDepart(depart).gareArrivee("Laval").quaiArrivee(1)
                .heureArrivee(depart.plusMinutes(28)).dureeMinutes(28).placesDisponibles(places)
                .etapes(List.of(new Etape().ordre(0).gare("Rennes").quai(2).heureDepart(depart),
                        new Etape().ordre(1).gare("Laval").quai(1).heureArrivee(depart.plusMinutes(28))));
    }
}
