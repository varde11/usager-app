package fr.cours.info.tp.ferroviaire.controllers;

import fr.cours.info.tp.ferroviaire.exceptions.SaisieInvalideException;
import fr.cours.info.tp.ferroviaire.services.UsagerService;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Page de recherche d'un trajet. */
@Controller
public class TrajetViewController {
    private final UsagerService service;

    @Autowired
    public TrajetViewController(UsagerService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String accueil(Model model) {
        return afficher(null, null, LocalDate.now().plusDays(1), model);
    }

    @GetMapping("/trajets")
    public String rechercher(
            @RequestParam("depart") String depart,
            @RequestParam("arrivee") String arrivee,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model) {
        try {
            model.addAttribute("trajets", service.rechercher(depart, arrivee, date));
        } catch (SaisieInvalideException erreur) {
            model.addAttribute("erreur", erreur.getMessage());
        }
        return afficher(depart, arrivee, date, model);
    }

    private String afficher(String depart, String arrivee, LocalDate date, Model model) {
        model.addAttribute("gares", service.listerGares());
        model.addAttribute("depart", depart);
        model.addAttribute("arrivee", arrivee);
        model.addAttribute("date", date);
        return "recherche";
    }
}
