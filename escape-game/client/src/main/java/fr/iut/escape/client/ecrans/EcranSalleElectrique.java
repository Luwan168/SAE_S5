package fr.iut.escape.client.ecrans;

import fr.iut.escape.client.Config;
import fr.iut.escape.client.DetecteurUsb;
import fr.iut.escape.client.EscapeApp;
import fr.iut.escape.client.ui.Salle;
import fr.iut.escape.client.ui.Ui;
import fr.iut.escape.client.ui.VueDocument;
import fr.iut.escape.common.Api.GameStateResponse;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Salle électrique : le joueur marche jusqu'au boîtier, saisit le code, le serveur coupe le courant du vrai
 * laser (MQTT), puis le joueur récupère la vraie clé USB et la branche sur le PC.
 * Toutes les coordonnées sont en pixels de salle_electrique.png (3840x2160).
 */
public final class EcranSalleElectrique extends Salle {

    private final EscapeApp app;
    private final Canvas lasers = new Canvas(Ui.W, Ui.H);
    private final Rectangle penombre = new Rectangle(Ui.W, Ui.H, Color.rgb(8, 8, 30, 0.45));
    private final Interaction boitier;
    /** Tant que le courant passe, les faisceaux barrent la zone jaune et noire. */
    private final Rectangle2D zoneDesLasers;
    private final Label etatIot = Ui.texte("", "etat-iot");
    private final Label alarme = Ui.texte("", "alarme");
    private DetecteurUsb detecteur = new DetecteurUsb();

    private final Timeline scintillement;
    private boolean courantCoupe;
    private double phase;

    public EcranSalleElectrique(EscapeApp app) {
        super("salle_electrique.png", 1920, 1990);
        this.app = app;

        sol(96, 336, 3648, 1728);
        obstacle("armoires électriques", 120, 408, 204, 1056);
        obstacle("établi", 360, 1728, 672, 204);
        obstacle("caisse", 3000, 1632, 264, 276);
        obstacle("bidons", 3228, 444, 384, 492);
        zoneDesLasers = obstacle("zone des lasers", 1248, 864, 1344, 720);

        lasers.setMouseTransparent(true);
        penombre.setMouseTransparent(true);
        penombre.setVisible(false);
        ajouterSousJoueur(lasers, penombre);
        boitier = interaction(1152, 36, 1536, 264, "Appuyez sur E pour utiliser le boîtier de commande",
                this::ouvrirBoitier);

        Button document = Ui.bouton("Document", () -> {
            Node[] popup = new Node[1];
            popup[0] = VueDocument.creer("Fermer", () -> fermer(popup[0]));
            ouvrir(popup[0]);
        });
        document.setFocusTraversable(false);
        document.setLayoutX(20);
        document.setLayoutY(20);

        etatIot.setLayoutX(940);
        etatIot.setLayoutY(118);
        etatIot.setPrefWidth(320);
        alarme.setLayoutX(240);
        alarme.setLayoutY(210);
        alarme.setPrefWidth(800);
        alarme.setVisible(false);

        ajouter(document, etatIot, alarme);
        indice("La clé USB est au centre, derrière les faisceaux. Le boîtier de commande est sur le mur du haut.");

        scintillement = new Timeline(new KeyFrame(Duration.millis(90), e -> dessinerLasers()));
        scintillement.setCycleCount(Animation.INDEFINITE);
        scintillement.play();

    }

    /** Faisceaux rouges dans la zone jaune et noire du décor. */
    private void dessinerLasers() {
        GraphicsContext g = lasers.getGraphicsContext2D();
        g.clearRect(0, 0, Ui.W, Ui.H);
        phase += 0.5;
        double s = Ui.ECHELLE;
        double[] horizontaux = {969, 1133, 1349, 1476};
        double[] verticaux = {1431, 2415};
        for (int passe = 0; passe < 2; passe++) {
            g.setStroke(passe == 0 ? Color.rgb(255, 40, 40, 0.25 + 0.1 * Math.sin(phase)) : Color.rgb(255, 120, 120));
            g.setLineWidth(passe == 0 ? 8 : 2);
            for (double y : horizontaux) {
                g.strokeLine(1297 * s, y * s, 2546 * s, y * s);
            }
            for (double x : verticaux) {
                g.strokeLine(x * s, 912 * s, x * s, 1535 * s);
            }
        }
    }

    private void ouvrirBoitier() {
        TextField champ = new TextField();
        champ.setPromptText("_ _ _ _ _");
        champ.setMaxWidth(260);
        champ.getStyleClass().add("code");
        champ.setTextFormatter(new TextFormatter<String>(saisie -> {
            saisie.setText(saisie.getText().toUpperCase());
            return saisie.getControlNewText().length() > 5 ? null : saisie;
        }));
        Label erreur = Ui.texte("", "erreur");
        Node[] popup = new Node[1];
        Runnable valider = () -> app.appel(() -> app.api.saisirCode(app.gameId, champ.getText()), accepte -> {
            if (accepte) {
                fermer(popup[0]);
                couperCourant();
            } else {
                erreur.setText("CODE INCORRECT");
                champ.clear();
            }
        }, erreur::setText);
        champ.setOnAction(e -> valider.run());
        popup[0] = Ui.popup(520,
                Ui.texte("BOÎTIER DE COMMANDE", "titre-popup"),
                Ui.texte("Alimentation du laser : ACTIVE\nCode de coupure (5 lettres) :", "normal"),
                champ, erreur,
                Ui.ligne(Ui.bouton("Valider", valider), Ui.bouton("Annuler", () -> fermer(popup[0]))));
        ouvrir(popup[0]);
        champ.requestFocus();
    }

    /** Le serveur a accepté le code et envoyé « off » à la carte : on éteint les faisceaux à l'écran. */
    private void couperCourant() {
        courantCoupe = true;
        scintillement.stop();
        lasers.getGraphicsContext2D().clearRect(0, 0, Ui.W, Ui.H);
        penombre.setVisible(true);
        boitier.activer(false);
        alarme.setVisible(false);
        retirerObstacle(zoneDesLasers);
        obstacle("machine", 1632, 1056, 576, 348);
        indice("Le courant est coupé, le laser s'éteint. Récupérez la clé USB dans la boîte, puis branchez-la sur cet ordinateur.");
        attendreCle();
    }

    /** Surveille les ports USB ; si le serveur ne répond pas au branchement, on recommence. */
    private void attendreCle() {
        detecteur = new DetecteurUsb();
        detecteur.demarrer(volume -> app.appel(() -> app.api.cleBranchee(app.gameId), etat -> cleDetectee(),
                message -> {
                    indice(message + " Débranchez puis rebranchez la clé USB.");
                    attendreCle();
                }));
    }

    private void cleDetectee() {
        Node[] popup = new Node[1];
        popup[0] = Ui.popup(520,
                Ui.texte("ALERTE SYSTÈME", "erreur"),
                Ui.texte("Clé USB détectée", "titre-popup"),
                Ui.texte("Une clé USB a été détectée sur votre ordinateur. "
                        + "Voulez-vous accéder à son contenu pour récupérer la preuve ?", "normal"),
                Ui.bouton("OK", () -> {
                    retirer(popup[0]);
                    ajouter(Ui.chargement("Fichiers en cours de téléchargement",
                            "Veuillez patienter, l'analyse peut prendre quelques instants…",
                            Config.DUREE_CHARGEMENT, () -> app.afficher(new EcranPreuves(app))));
                }));
        ouvrir(popup[0]);
    }

    /**
     * Le client ne parle jamais au laser : il reçoit l'état de la partie du serveur, qui écoute MQTT.
     */
    @Override
    public void etatRecu(GameStateResponse etat) {
        if (!etat.brokerConnected()) {
            etatIot.setText("IoT : broker MQTT injoignable");
        } else if (!courantCoupe) {
            etatIot.setText("IoT : laser sous tension");
        } else {
            etatIot.setText(etat.iotConfirmed() ? "IoT : laser éteint (confirmé par la carte)"
                    : "IoT : ordre envoyé, attente de la carte");
        }
        alarme.setText("ALARME ! Faisceau laser coupé : -" + etat.laserPenalty()
                + " s par seconde. Coupez d'abord le courant.");
        alarme.setVisible(etat.laserCut() && !courantCoupe);
    }

    @Override
    public void quitter() {
        super.quitter();
        scintillement.stop();
        detecteur.arreter();
    }
}
