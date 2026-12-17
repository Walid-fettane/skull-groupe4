package fr.miage.skull.facade;

import org.springframework.stereotype.Component;
import java.util.Random;

// Calcul aléatoire à résoudre pour payer
@Component
public class GenerateurCalcul {

    public record Calcul(String operation, int resultat) {
    }

    private final Random random = new Random();

    public Calcul generer() {
        int a = 2 + random.nextInt(8); // entre 2 et 9
        int b = 2 + random.nextInt(8);
        if (random.nextBoolean()) {
            return new Calcul(a + " x " + b, a * b);
        }
        return new Calcul(a + " + " + b, a + b);
    }
}
