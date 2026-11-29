package fr.iut.escape.client.ecrans;

import fr.iut.escape.client.EscapeApp;
import fr.iut.escape.client.Textes;
import fr.iut.escape.client.ui.Salle;
import fr.iut.escape.client.ui.VueDocument;
import javafx.scene.Node;

/**
 * Salle de jugement : discours du juge, mission, témoignage.
 * Pendant le dialogue le joueur est figé ; ensuite il marche jusqu'au bureau du juge, prend la déposition,
 * puis sort par le bas du tapis rouge.
 * Toutes les coordonnées sont en pixels de salle_jugement.png (3840x2160).
 */
public final class EcranTribunal extends Salle {

    private final EscapeApp app;
    private final Interaction feuille;
    private boolean documentPris;
    private boolean sorti;

    public EcranTribunal(EscapeApp app) {
        super("salle_jugement.png", 1920, 1430);
        this.app = app;

        sol(96, 324, 3648, 1740);
        obstacle("estrade du juge", 1248, 324, 1344, 468);
        obstacle("bureau du greffier", 336, 624, 636, 372);
        obstacle("barre des témoins", 2880, 576, 768, 480);
        obstacle("table de gauche", 576, 1032, 984, 384);
        obstacle("table de droite", 2304, 1032, 984, 384);
        obstacle("armoires", 120, 1116, 192, 468);
        obstacle("barrière gauche", 96, 1524, 1632, 96);
        obstacle("barrière droite", 2112, 1524, 1632, 96);
        obstacle("bancs de gauche", 288, 1680, 1344, 384);
        obstacle("bancs de droite", 2256, 1680, 1344, 384);

        feuille = interaction(1536, 528, 204, 108, "Appuyez sur E pour lire la déposition", this::lireDocument);
        feuille.activer(false);

        dialogue(Textes.tribunal(app.pseudo), () -> {
            feuille.activer(true);
            indice("Le témoin a terminé. Examinez la salle : flèches ou ZQSD pour marcher, E pour interagir.");
        });
    }

    private void lireDocument() {
        Node[] popup = new Node[1];
        popup[0] = VueDocument.creer("Prendre le document", () -> {
            fermer(popup[0]);
            feuille.activer(false);
            documentPris = true;
            indice("Vous emportez la déposition. Sortez par le bas du tapis pour rejoindre la salle électrique.");
        });
        ouvrir(popup[0]);
    }

    /** La sortie : le bas du tapis rouge, entre les deux rangées de bancs. */
    @Override
    protected void apresDeplacement() {
        boolean surLaSortie = joueur.y() > 2020 && joueur.x() > 1728 && joueur.x() < 2112;
        if (!surLaSortie || sorti) {
            return;
        }
        if (documentPris) {
            sorti = true;
            app.afficher(new EcranSalleElectrique(app));
        } else {
            indice("Vous ne pouvez pas quitter l'audience sans la déposition du témoin.");
        }
    }
}
