package fr.miage.skull.client;

// Classe de démarrage du JAR (java -jar skull-client.jar).
// On ne peut pas démarrer directement avec SkullClientApp : elle hérite de
// Application (JavaFX), et Java refuse de la lancer depuis un JAR.
// Launcher n'hérite de rien, donc Java l'accepte.
public class Launcher {

    public static void main(String[] args) {
        // on passe simplement la main à la vraie application
        SkullClientApp.main(args);
    }
}