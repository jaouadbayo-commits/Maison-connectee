package com.maison.model;

import java.time.LocalDateTime;

/** Une ligne du journal d'événements (RF28). */
public record Evenement(long id, Integer idUtilisateur, String type, String detail, LocalDateTime dateHeure) {}