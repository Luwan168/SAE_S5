package fr.iut.escape.client;

import fr.iut.escape.client.ecrans.EcranAccueil;
import fr.iut.escape.client.ecrans.EcranVerdict;
import fr.iut.escape.client.ui.Ecran;
import fr.iut.escape.client.ui.Ui;
import fr.iut.escape.common.Api.GameStateResponse;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.NumberBinding;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Fenêtre du jeu : affiche un écran à la fois et garde la partie en cours.
 * Pendant une partie, elle interroge le serveur deux fois par seconde pour le chrono et transmet
 * l'état reçu à l'écran affiché (voir Ecran.etatRecu).
 */
public class EscapeApp extends Application {

    public final ApiClient api = new ApiClient(Config.SERVEUR);
    /** Renseignés par l'écran du pseudo, une fois la partie créée sur le serveur. */
    public String gameId;
    public String pseudo;

    private final Pane cadre = new Pane();
    /** Chrono affiché en haut à droite, par-dessus tous les écrans. */
    private final Label chrono = Ui.texte("", "chrono");
    private final Timeline sondage = new Timeline(new KeyFrame(Duration.millis(500), e -> interroger()));
    private Ecran courant;
    private boolean partieFinie;
    private boolean requeteEnCours;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        cadre.setMinSize(Ui.W, Ui.H);
        cadre.setMaxSize(Ui.W, Ui.H);
        StackPane racine = new StackPane(cadre);
        racine.setStyle("-fx-background-color: black;");
        NumberBinding echelle = Bindings.min(racine.widthProperty().divide(Ui.W), racine.heightProperty().divide(Ui.H));
        cadre.scaleXProperty().bind(echelle);
        cadre.scaleYProperty().bind(echelle);

        chrono.setMouseTransparent(true);
        chrono.setVisible(false);
        chrono.setLayoutY(14);
        chrono.layoutXProperty().bind(chrono.widthProperty().negate().add(Ui.W - 14));
        sondage.setCycleCount(Animation.INDEFINITE);

        Scene scene = new Scene(racine, Ui.W, Ui.H);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        stage.setTitle(Textes.TITRE);
        stage.setScene(scene);
        if (Config.KIOSQUE) {
            stage.setAlwaysOnTop(true);
            stage.setFullScreen(true);
            stage.setFullScreenExitHint("");
            stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        }
        stage.show();

        afficher(new EcranAccueil(this));
    }

    public void afficher(Ecran ecran) {
        if (courant != null) {
            courant.quitter();
        }
        courant = ecran;
        if (ecran instanceof EcranAccueil) {
            sondage.stop();
            gameId = null;
            chrono.setVisible(false);
        }
        cadre.getChildren().setAll(ecran, chrono);
    }

    /** Appelé quand le serveur a créé la partie : le chrono démarre. */
    public void demarrerPartie(String id, String nom) {
        gameId = id;
        pseudo = nom;
        partieFinie = false;
        chrono.setText("");
        chrono.setVisible(true);
        sondage.play();
        interroger();
    }

    /** Appelé par l'écran du verdict : le chrono s'arrête et affiche le temps final. */
    public void finirPartie() {
        partieFinie = true;
        sondage.stop();
    }

    public void afficherTempsFinal(long secondes) {
        majChrono(secondes, false, 0);
    }

    private void interroger() {
        if (gameId == null || partieFinie || requeteEnCours) {
            return;
        }
        requeteEnCours = true;
        String id = gameId;
        appel(() -> api.etat(id), etat -> {
            requeteEnCours = false;
            if (!id.equals(gameId) || partieFinie) {
                return;
            }
            majChrono(etat.remainingSeconds(), etat.laserCut(), etat.laserPenalty());
            courant.etatRecu(etat);
            if (etat.timeUp()) {
                afficher(new EcranVerdict(this));
            }
        }, message -> {
            requeteEnCours = false;
            chrono.setText("TEMPS --:--  (serveur injoignable)");
        });
    }

    private void majChrono(long secondes, boolean laserCoupe, int penalite) {
        String texte = String.format("TEMPS %02d:%02d", secondes / 60, secondes % 60);
        chrono.setText(laserCoupe ? texte + "   LASER -" + penalite + " s/s" : texte);
        chrono.getStyleClass().remove("chrono-alerte");
        if (laserCoupe || secondes <= 60) {
            chrono.getStyleClass().add("chrono-alerte");
        }
    }

    /** Exécute un appel au serveur hors du fil JavaFX, puis revient dessus avec le résultat. */
    public <T> void appel(Callable<T> tache, Consumer<T> succes, Consumer<String> echec) {
        CompletableFuture.supplyAsync(() -> {
            try {
                return tache.call();
            } catch (Exception e) {
                throw new IllegalStateException(e.getMessage(), e);
            }
        }).whenComplete((resultat, erreur) -> Platform.runLater(() -> {
            if (erreur == null) {
                succes.accept(resultat);
            } else {
                Throwable cause = erreur.getCause() != null ? erreur.getCause() : erreur;
                echec.accept(cause.getMessage());
            }
        }));
    }
}
