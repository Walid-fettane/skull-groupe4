package fr.miage.skull.controleur;

import fr.miage.skull.exceptions.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(JoueurIntrouvableException.class)
    public ResponseEntity<String> introuvable(JoueurIntrouvableException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
    }

    @ExceptionHandler({EmailDejaUtiliseException.class, SignalementDejaExistantException.class})
    public ResponseEntity<String> conflit(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
    }

    @ExceptionHandler(ActionImpossibleException.class)
    public ResponseEntity<String> actionImpossible(ActionImpossibleException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(e.getMessage());
    }

    @ExceptionHandler(AccesInterditException.class)
    public ResponseEntity<String> accesInterdit(AccesInterditException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
    }
}
