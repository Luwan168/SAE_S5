package fr.iut.escape.client.ecrans;

import fr.iut.escape.client.EscapeApp;
import fr.iut.escape.client.Textes;
import fr.iut.escape.client.ui.Ecran;
import fr.iut.escape.client.ui.Ui;
import javafx.geometry.Pos;
import javafx.scene.layout.VBox;

/** Page d'ouverture : titre du jeu et bouton « Commencer ». */
public final class EcranAccueil extends Ecran {

    public EcranAccueil(EscapeApp app) {
        super("salle_jugement.png");
        VBox contenu = new VBox(30,
                Ui.texte(Textes.TITRE, "titre"),
                Ui.texte(Textes.SOUS_TITRE, "sous-titre"),
                Ui.bouton("Commencer", () -> app.afficher(new EcranPseudo(app))));
        contenu.setAlignment(Pos.CENTER);
        ajouter(Ui.centre(true, contenu));
    }
}
