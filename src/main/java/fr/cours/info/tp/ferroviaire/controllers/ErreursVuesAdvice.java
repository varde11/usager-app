package fr.cours.info.tp.ferroviaire.controllers;

import fr.cours.info.tp.ferroviaire.exceptions.GestionException;
import fr.cours.info.tp.ferroviaire.exceptions.SaisieInvalideException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Affiche une page d'erreur compréhensible par l'usager. */
@ControllerAdvice(assignableTypes = {TrajetViewController.class, ReservationViewController.class})
public class ErreursVuesAdvice {
    @ExceptionHandler
    public String erreurGestion(GestionException erreur, Model model, HttpServletResponse reponse) {
        reponse.setStatus(erreur.getStatut().value());
        model.addAttribute("erreur", erreur.getMessage());
        return "erreur";
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String saisieInvalide(SaisieInvalideException erreur, Model model) {
        model.addAttribute("erreur", erreur.getMessage());
        return "erreur";
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String parametreInvalide(Model model) {
        model.addAttribute("erreur", "Une valeur est absente ou invalide");
        return "erreur";
    }
}
