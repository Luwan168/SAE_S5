package fr.iut.escape.client.ecrans;

import fr.iut.escape.client.EscapeApp;
import fr.iut.escape.client.ui.Ecran;
import fr.iut.escape.client.ui.Ui;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

/** Saisie du pseudo ; la partie est créée sur le serveur à la validation. */
public final class EcranPseudo extends Ecran {

    public EcranPseudo(EscapeApp app) {
        super("salle_jugement.png");
        TextField champ = new TextField();
        champ.setPromptText("Votre pseudo");
        champ.setMaxWidth(320);
        champ.setTextFormatter(new TextFormatter<String>(
                saisie -> saisie.getControlNewText().length() > 16 ? null : saisie));
        Label erreur = Ui.texte("", "erreur");
        Button valider = Ui.bouton("Valider", () -> { });
        Runnable creer = () -> {
            if (champ.getText().isBlank()) {
                erreur.setText("Entrez un pseudo pour comparaître.");
                return;
            }
            valider.setDisable(true);
            app.appel(() -> app.api.creerPartie(champ.getText()), partie -> {
                app.demarrerPartie(partie.gameId(), partie.pseudo());
                app.afficher(new EcranTribunal(app));
            }, message -> {
                erreur.setText(message);
                valider.setDisable(false);
            });
        };
        valider.setOnAction(e -> creer.run());
        champ.setOnAction(e -> creer.run());

        ajouter(Ui.popup(520,
                Ui.texte("IDENTITÉ DE L'ACCUSÉ", "titre-popup"),
                Ui.texte("Le juge vous appellera par ce nom pendant le procès.", "normal"),
                champ, erreur, valider));
    }
}
