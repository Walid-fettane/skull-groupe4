package fr.miage.skull.controleur;

import fr.miage.skull.exceptions.AchatInterditException;
import fr.miage.skull.exceptions.ConflitException;
import fr.miage.skull.exceptions.IntrouvableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Transforme les exceptions métier en codes HTTP
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IntrouvableException.class)
    public ResponseEntity<String> introuvable(IntrouvableException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    }

    @ExceptionHandler(ConflitException.class)
    public ResponseEntity<String> conflit(ConflitException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
    }

    @ExceptionHandler(AchatInterditException.class)
    public ResponseEntity<String> interdit(AchatInterditException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
    }
}
