package fr.miage.skull;

import fr.miage.skull.facade.GenerateurCalcul;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenerateurCalculTest {

    private final List<GenerateurCalcul.Calcul> calculs =
            Stream.generate(new GenerateurCalcul()::generer).limit(1000).toList();

    @Test
    void leResultatCorrespondALOperation() {
        for (GenerateurCalcul.Calcul calcul : calculs) {
            String[] morceaux = calcul.operation().split(" ");
            int a = Integer.parseInt(morceaux[0]);
            int b = Integer.parseInt(morceaux[2]);
            int attendu = morceaux[1].equals("x") ? a * b : a + b;
            assertEquals(attendu, calcul.resultat(), calcul.operation());
        }
    }

    @Test
    void lesNombresSontEntreDeuxEtNeuf() {
        for (GenerateurCalcul.Calcul calcul : calculs) {
            String[] morceaux = calcul.operation().split(" ");
            for (String nombre : List.of(morceaux[0], morceaux[2])) {
                int valeur = Integer.parseInt(nombre);
                assertTrue(valeur >= 2 && valeur <= 9, calcul.operation());
            }
        }
    }

    @Test
    void lesAdditionsEtLesMultiplicationsSontProposees() {
        Set<String> operateurs = new HashSet<>();
        calculs.forEach(calcul -> operateurs.add(calcul.operation().split(" ")[1]));

        assertEquals(Set.of("+", "x"), operateurs);
    }
}
