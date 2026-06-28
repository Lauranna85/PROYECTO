package com.club.archery.championship.application;

public class ChampionshipNotFoundException extends RuntimeException {

    public ChampionshipNotFoundException(Long championshipId) {
        super("No se encontro el campeonato " + championshipId + ".");
    }
}
