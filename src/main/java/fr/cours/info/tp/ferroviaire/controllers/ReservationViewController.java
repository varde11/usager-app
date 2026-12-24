package fr.cours.info.tp.ferroviaire.controllers;

import fr.cours.info.tp.ferroviaire.exceptions.GestionException;
import fr.cours.info.tp.ferroviaire.services.UsagerService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.openapitools.model.DemandeReservation;
import org.openapitools.model.PositionPlace;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Pages de réservation, de suivi et d'annulation. */
@Controller
public class ReservationViewController {
    private final UsagerService service;

    @Autowired
    public ReservationViewController(UsagerService service) {
        this.service = service;
    }

    @GetMapping("/reservations/saisie")
    public String saisir(
            @RequestParam("trajetId") Long trajetId,
            @RequestParam("depart") String depart,
            @RequestParam("arrivee") String arrivee, Model model) {
        DemandeReservation demande = new DemandeReservation(trajetId, depart, arrivee, "");
        model.addAttribute("demande", demande);
        return afficherFormulaire(demande, model);
    }

    @PostMapping("/reservations")
    public String reserver(
            @Valid @ModelAttribute("demande") DemandeReservation demande, BindingResult saisie,
            Model model, RedirectAttributes attributs) {
        if (saisie.hasErrors()) {
            model.addAttribute("erreur", "Indiquez votre nom, en 100 caractères au plus");
            return afficherFormulaire(demande, model);
        }
        try {
            UUID id = service.reserver(demande).getId();
            attributs.addFlashAttribute("message", "Votre place est réservée");
            return "redirect:/reservations/" + id;
        } catch (GestionException erreur) {
            model.addAttribute("erreur", erreur.getMessage());
            return afficherFormulaire(demande, model);
        }
    }

    @GetMapping("/reservations")
    public String retrouver(@RequestParam("id") UUID id) {
        return "redirect:/reservations/" + id;
    }

    @GetMapping("/reservations/{id}")
    public String consulter(@PathVariable("id") UUID id, Model model) {
        model.addAttribute("reservation", service.consulterReservation(id));
        return "reservation";
    }

    @PostMapping("/reservations/{id}/annuler")
    public String annuler(@PathVariable("id") UUID id, RedirectAttributes attributs) {
        service.annuler(id);
        attributs.addFlashAttribute("message", "Votre réservation est annulée");
        return "redirect:/";
    }

    private String afficherFormulaire(DemandeReservation demande, Model model) {
        model.addAttribute("portion", service.decrirePortion(
                demande.getTrajetId(), demande.getGareDepart(), demande.getGareArrivee()));
        model.addAttribute("positions", PositionPlace.values());
        return "reservation_saisie";
    }
}
