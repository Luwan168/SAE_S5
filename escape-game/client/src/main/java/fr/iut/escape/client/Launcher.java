package fr.iut.escape.client;

/**
 * Point d'entrée à lancer depuis IntelliJ (clic droit, Run).
 * Passer par cette classe évite l'erreur « JavaFX runtime components are missing ».
 */
public final class Launcher {

    public static void main(String[] args) {
        EscapeApp.main(args);
    }
}
