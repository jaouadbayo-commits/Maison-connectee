package com.maison.service;

/** Exception de base de l'application. */
public class MaisonException extends RuntimeException {
    public MaisonException(String message) {
        super(message);
    }

    public MaisonException(String message, Throwable cause) {
        super(message, cause);
    }
}