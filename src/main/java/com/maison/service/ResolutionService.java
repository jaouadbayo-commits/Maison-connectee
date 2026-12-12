package com.maison.service;

import com.maison.model.Action;
import com.maison.model.Regle;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Résolution des conflits entre règles (RG5) et anti-boucle (RG9). */
public class ResolutionService {

    /** Résultat d'un tick : actions à exécuter et conflits à consigner dans le journal. */
    public record Resultat(List<Action> aExecuter, List<String> conflits) {}

    /** Un couple (règle, action) candidat à l'exécution. */
    private record Candidat(Regle regle, Action action) {}

    /** Dernier déclenchement de chaque règle, indexé par son identifiant. */
    private final Map<Integer, LocalDateTime> derniereExecution = new HashMap<>();

    /** RG9 : une règle ne peut être redéclenchée qu'après son délai minimal. */
    public boolean antiBoucleOk(Regle regle, LocalDateTime maintenant) {
        LocalDateTime dernier = derniereExecution.get(regle.getId());
        return dernier == null
                || !maintenant.isBefore(dernier.plusSeconds(regle.getDelaiMinSecondes()));
    }

    /**
     * RG5 : pour chaque appareil commandé par plusieurs règles, seule l'action de la règle
     * de priorité la plus haute est conservée. À priorité égale, la règle la plus récente
     * l'emporte (approximée par l'identifiant le plus élevé).
     * Les actions sur scénario ne sont pas en conflit et sont toujours conservées.
     */
    public Resultat resoudre(List<Regle> declenchees, LocalDateTime maintenant) {
        List<Candidat> candidats = new ArrayList<>();
        for (Regle regle : declenchees) {
            if (!antiBoucleOk(regle, maintenant)) {
                continue; // RG9 : délai minimal non écoulé
            }
            for (Action action : regle.getActions()) {
                candidats.add(new Candidat(regle, action));
            }
        }

        List<Action> aExecuter = new ArrayList<>();
        List<String> conflits = new ArrayList<>();

        // Groupement par appareil, en gardant l'ordre d'arrivée
        Map<Integer, List<Candidat>> parAppareil = new LinkedHashMap<>();
        for (Candidat c : candidats) {
            if (c.action().getIdAppareil() == null) {
                aExecuter.add(c.action()); // action sur scénario : pas de conflit
            } else {
                parAppareil.computeIfAbsent(c.action().getIdAppareil(), k -> new ArrayList<>()).add(c);
            }
        }

        Comparator<Candidat> ordre = Comparator
                .comparingInt((Candidat c) -> c.regle().getPriorite())
                .thenComparingInt(c -> c.regle().getId())
                .reversed();

        for (Map.Entry<Integer, List<Candidat>> groupe : parAppareil.entrySet()) {
            List<Candidat> tries = new ArrayList<>(groupe.getValue());
            tries.sort(ordre);
            Candidat gagnant = tries.get(0);
            aExecuter.add(gagnant.action());

            for (int i = 1; i < tries.size(); i++) {
                Candidat perdant = tries.get(i);
                conflits.add("Conflit sur l'appareil " + groupe.getKey()
                        + " : la règle « " + gagnant.regle().getNom()
                        + " » (priorité " + gagnant.regle().getPriorite()
                        + ") l'emporte sur « " + perdant.regle().getNom()
                        + " » (priorité " + perdant.regle().getPriorite() + ")");
            }
        }

        // Une règle exécutée est mémorisée pour l'anti-boucle
        for (Candidat c : candidats) {
            if (aExecuter.contains(c.action())) {
                derniereExecution.put(c.regle().getId(), maintenant);
            }
        }

        return new Resultat(aExecuter, conflits);
    }
}