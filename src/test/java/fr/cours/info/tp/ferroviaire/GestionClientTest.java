package fr.cours.info.tp.ferroviaire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import fr.cours.info.tp.ferroviaire.clients.GestionClient;
import fr.cours.info.tp.ferroviaire.exceptions.GestionException;
import java.io.IOException;
import java.time.LocalDate;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GestionClientTest {
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer serveur = MockRestServiceServer.bindTo(builder).build();
    private final GestionClient client = new GestionClient(builder, "http://gestion");

    @Test
    void consulter_train() {
        serveur.expect(requestTo("http://gestion/train/consulter?matricule=8921")).andRespond(
                withSuccess("{\"matricule\":\"8921\",\"type\":\"TGV\",\"wagons\":[]}", MediaType.APPLICATION_JSON));
        assertEquals("8921", client.consulterTrain("8921").getMatricule());
    }

    @Test
    void rechercher_encode_les_parametres() {
        serveur.expect(requestTo(Matchers.startsWith("http://gestion/trajets")))
                .andExpect(queryParam("depart", "Le%20Mans")).andExpect(queryParam("date", "2030-01-02"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        assertEquals(0, client.rechercherTrajets("Le Mans", "Rennes", LocalDate.of(2030, 1, 2)).size());
    }

    @Test
    void annuler() {
        UUID id = UUID.randomUUID();
        serveur.expect(requestTo("http://gestion/reservations/" + id)).andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));
        client.annulerReservation(id);
        serveur.verify();
    }

    @Test
    void erreur_metier_transmise() {
        serveur.expect(requestTo("http://gestion/trajets/1")).andRespond(withStatus(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"code\":\"RESSOURCE_INTROUVABLE\",\"message\":\"Trajet inconnu : 1\"}"));
        GestionException erreur = assertThrows(GestionException.class, () -> client.consulterTrajet(1L));
        assertEquals(HttpStatus.NOT_FOUND, erreur.getStatut());
        assertEquals("Trajet inconnu : 1", erreur.getMessage());
    }

    @Test
    void gestion_en_panne() {
        serveur.expect(requestTo("http://gestion/gares")).andRespond(withServerError());
        assertEquals(HttpStatus.BAD_GATEWAY,
                assertThrows(GestionException.class, client::listerGares).getStatut());
    }

    @Test
    void reponse_illisible() {
        serveur.expect(requestTo("http://gestion/gares")).andRespond(
                withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.TEXT_HTML).body("<html></html>"));
        assertEquals(HttpStatus.BAD_GATEWAY,
                assertThrows(GestionException.class, client::listerGares).getStatut());
    }

    @Test
    void gestion_arretee() {
        serveur.expect(requestTo("http://gestion/gares")).andRespond(withException(new IOException("arrêt")));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE,
                assertThrows(GestionException.class, client::listerGares).getStatut());
    }
}
