package fr.miage.skull.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(SalonNotFoundException.class)
    public ResponseEntity<String> salonNotFoundException(SalonNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Configu");
    }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<String> badRequest(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<String> conflict (Exception e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
    }

    @ExceptionHandler(ConfigurationPartieInvalideException.class)
    public ResponseEntity<String> handleConfigurationPartieInvalide(ConfigurationPartieInvalideException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Configuration de la partie invalide");
    }

    @ExceptionHandler(DebutDeLaPartieImpossibleException.class)
    public ResponseEntity<String> handleDebutImpossible(DebutDeLaPartieImpossibleException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body("Impossible de démarrer la partie");
    }

    @ExceptionHandler(GameNotFoundException.class)
    public ResponseEntity<String> handleGameNotFound(GameNotFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Partie introuvable");
    }
}
