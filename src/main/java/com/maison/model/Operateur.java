package com.maison.model;

/** Opérateurs de comparaison. Le symbole est celui stocké en base. */
public enum Operateur {
    INFERIEUR("<"),
    INFERIEUR_EGAL("<="),
    SUPERIEUR(">"),
    SUPERIEUR_EGAL(">="),
    EGAL("="),
    DIFFERENT("!=");

    private final String symbole;

    Operateur(String symbole) {
        this.symbole = symbole;
    }

    public String getSymbole() {
        return symbole;
    }

    /** Retrouve l'opérateur à partir du symbole lu en base. */
    public static Operateur depuisSymbole(String symbole) {
        for (Operateur op : values()) {
            if (op.symbole.equals(symbole)) {
                return op;
            }
        }
        throw new IllegalArgumentException("Opérateur inconnu : " + symbole);
    }
}