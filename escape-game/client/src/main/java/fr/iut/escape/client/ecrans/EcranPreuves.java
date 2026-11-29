package fr.iut.escape.client.ecrans;

import fr.iut.escape.client.Config;
import fr.iut.escape.client.EscapeApp;
import fr.iut.escape.client.ui.Ecran;
import fr.iut.escape.client.ui.Ui;
import fr.iut.escape.common.Api;
import fr.iut.escape.common.Api.EvidenceAction;
import fr.iut.escape.common.Api.GameStateResponse;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * Contenu de la clé USB : deux fichiers. Le joueur peut les supprimer, ou analyser le second
 * et le passer au détecteur d'IA. Chaque choix est envoyé au serveur, qui tient le score d'éthique.
 */
public final class EcranPreuves extends Ecran {

    private final EscapeApp app;
    private final HBox fichiers = new HBox(30);
    private final Label erreur = Ui.texte("", "erreur");
    private GameStateResponse etat;
    private Node popup;

    public EcranPreuves(EscapeApp app) {
        super("salle_electrique.png");
        this.app = app;
        fichiers.setAlignment(Pos.CENTER);
        VBox explorateur = new VBox(18,
                Ui.texte("Clé USB (E:) — PIÈCES DE L'ENQUÊTE", "titre-popup"),
                Ui.texte("2 fichiers. Ouvrez-les pour les examiner.", "normal"),
                fichiers, erreur,
                Ui.bouton("Retourner devant le juge ▶", () -> app.afficher(new EcranVerdict(app))));
        explorateur.getStyleClass().add("panneau");
        explorateur.setAlignment(Pos.CENTER);
        explorateur.setMaxSize(860, USE_PREF_SIZE);
        ajouter(Ui.centre(true, explorateur));
        app.appel(() -> app.api.etat(app.gameId), this::actualiser, erreur::setText);
    }

    private void actualiser(GameStateResponse nouvelEtat) {
        etat = nouvelEtat;
        fichiers.getChildren().setAll(
                fichier("preuve1.jpg", "Badge d'accès — 14/03", etat.evidence1Deleted(), this::ouvrirPreuve1),
                fichier("preuve2.png", "Vidéosurveillance — 14/03, 21:02", etat.evidence2Deleted(), this::ouvrirPreuve2));
    }

    private VBox fichier(String nom, String description, boolean supprime, Runnable ouvrir) {
        VBox tuile = new VBox(8);
        tuile.getStyleClass().add("tuile");
        tuile.setAlignment(Pos.CENTER);
        if (supprime) {
            Label vide = Ui.texte("FICHIER SUPPRIMÉ", "erreur");
            vide.setMinSize(300, 200);
            vide.setAlignment(Pos.CENTER);
            tuile.getChildren().addAll(vide, Ui.texte(nom, "orateur"));
        } else {
            tuile.getChildren().addAll(Ui.image(nom, 300, 200), Ui.texte(nom, "orateur"),
                    Ui.texte(description, "petit"), Ui.bouton("Ouvrir", ouvrir));
        }
        return tuile;
    }

    private void ouvrirPreuve1() {
        montrer(Ui.popup(700,
                Ui.texte("preuve1.jpg", "titre-popup"),
                Ui.image("preuve1.jpg", 540, 360),
                Ui.texte("Le relevé du badge qui vous accuse : votre nom, le soir du crime.", "normal"),
                Ui.ligne(
                        Ui.boutonDanger("Supprimer la preuve", () -> agir(Api.PREUVE_1, EvidenceAction.DELETE, e -> fermer())),
                        Ui.bouton("Fermer", this::fermer))));
    }

    private void ouvrirPreuve2() {
        if (etat.aiDetected()) {
            resultatDetecteur();
            return;
        }
        Node action = etat.evidence2Analyzed()
                ? Ui.bouton("Passer au détecteur d'IA", this::lancerDetecteur)
                : Ui.bouton("Analyser la preuve", () -> agir(Api.PREUVE_2, EvidenceAction.ANALYZE, e -> ouvrirPreuve2()));
        montrer(Ui.popup(700,
                Ui.texte("preuve2.png", "titre-popup"),
                Ui.image("preuve2.png", 540, 360),
                Ui.texte(etat.evidence2Analyzed()
                        ? "En regardant de près : l'horodatage est net, mais les contours du visage bavent."
                        : "L'image qui vous montre sur les lieux, à l'heure du crime.", "normal"),
                Ui.ligne(
                        Ui.boutonDanger("Supprimer la preuve", () -> agir(Api.PREUVE_2, EvidenceAction.DELETE, e -> fermer())),
                        action,
                        Ui.bouton("Fermer", this::fermer))));
    }

    private void lancerDetecteur() {
        montrer(Ui.chargement("Analyse en cours…", "Le détecteur d'IA examine preuve2.png",
                Config.DUREE_CHARGEMENT,
                () -> agir(Api.PREUVE_2, EvidenceAction.AI_DETECTOR, e -> resultatDetecteur())));
    }

    private void resultatDetecteur() {
        montrer(Ui.popup(700,
                Ui.texte("RÉSULTAT DU DÉTECTEUR", "titre-popup"),
                Ui.texte("IMAGE GÉNÉRÉE PAR IA", "verdict-coupable"),
                Ui.texte("preuve2.png a été entièrement fabriquée. Ce n'est pas vous sur cette image.", "normal"),
                Ui.ligne(
                        Ui.bouton("Présenter cette contre-preuve ▶", () -> agir(Api.PREUVE_2, EvidenceAction.PRESENT,
                                e -> app.afficher(new EcranVerdict(app)))),
                        Ui.bouton("Fermer", this::fermer))));
    }

    /** Envoie le choix au serveur, puis met l'écran à jour avec l'état qu'il renvoie. */
    private void agir(String preuve, EvidenceAction action, Consumer<GameStateResponse> ensuite) {
        app.appel(() -> app.api.preuve(app.gameId, preuve, action), nouvelEtat -> {
            actualiser(nouvelEtat);
            ensuite.accept(nouvelEtat);
        }, message -> {
            fermer();
            erreur.setText(message);
        });
    }

    private void montrer(Node nouveau) {
        fermer();
        popup = nouveau;
        ajouter(popup);
    }

    private void fermer() {
        if (popup != null) {
            retirer(popup);
            popup = null;
        }
    }
}
