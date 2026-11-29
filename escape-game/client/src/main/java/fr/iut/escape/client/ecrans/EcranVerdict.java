package fr.iut.escape.client.ecrans;

import fr.iut.escape.client.EscapeApp;
import fr.iut.escape.client.Textes;
import fr.iut.escape.client.ui.Dialogue;
import fr.iut.escape.client.ui.Dialogue.Replique;
import fr.iut.escape.client.ui.Ecran;
import fr.iut.escape.client.ui.Ui;
import fr.iut.escape.common.Api.VerdictResponse;

/** Verdict du juge, calculé par le serveur à partir des preuves et des choix du joueur. */
public final class EcranVerdict extends Ecran {

    private final EscapeApp app;
    private final Dialogue dialogue = new Dialogue();

    public EcranVerdict(EscapeApp app) {
        super("salle_jugement.png");
        this.app = app;
        app.finirPartie();
        ajouter(dialogue);
        dialogue.dire(Textes.JUGE, "La cour se retire pour délibérer…");
        app.appel(() -> app.api.verdict(app.gameId), this::annoncer, message -> dialogue.dire("", message));
    }

    private void annoncer(VerdictResponse verdict) {
        app.afficherTempsFinal(verdict.remainingSeconds());
        long reste = verdict.remainingSeconds();
        String temps = verdict.timeUp() ? "Temps écoulé"
                : String.format("Temps restant : %02d:%02d", reste / 60, reste % 60);
        dialogue.jouer(verdict.judgeSpeech().stream().map(phrase -> new Replique(Textes.JUGE, phrase)).toList(),
                () -> {
                    retirer(dialogue);
                    ajouter(Ui.popup(760,
                            Ui.texte(verdict.title(), verdict.innocent() ? "verdict-innocent" : "verdict-coupable"),
                            Ui.texte("Score d'éthique : " + (verdict.ethicsScore() > 0 ? "+" : "") + verdict.ethicsScore(),
                                    "titre-popup"),
                            Ui.texte(temps, "normal"),
                            Ui.texte(String.join("\n", verdict.ethicsDetails()), "normal"),
                            Ui.bouton("Rejouer", () -> app.afficher(new EcranAccueil(app)))));
                });
    }
}
