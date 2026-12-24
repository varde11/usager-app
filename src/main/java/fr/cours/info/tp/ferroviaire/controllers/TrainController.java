package fr.cours.info.tp.ferroviaire.controllers;

import fr.cours.info.tp.ferroviaire.exceptions.GestionException;
import fr.cours.info.tp.ferroviaire.services.UsagerService;
import org.openapitools.model.Erreur;
import org.openapitools.model.Train;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Consultation d'un train, obtenu auprès de l'application gestionnaire. */
@RestController
public class TrainController {
    private final UsagerService service;

    @Autowired
    public TrainController(UsagerService service) {
        this.service = service;
    }

    @GetMapping("/train")
    public Train consulterTrain(@RequestParam("matricule") String matricule) {
        return service.consulterTrain(matricule);
    }

    @ExceptionHandler
    public ResponseEntity<Erreur> erreur(GestionException erreur) {
        return ResponseEntity.status(erreur.getStatut()).body(new Erreur(erreur.getCode(), erreur.getMessage()));
    }
}
