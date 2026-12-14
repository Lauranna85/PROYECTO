package com.club.archery.palmares.application;

public class PalmaresNotFoundException extends RuntimeException {

    public PalmaresNotFoundException(Long championshipId) {
        super("No se encontró el campeonato " + championshipId + ".");
    }
}
