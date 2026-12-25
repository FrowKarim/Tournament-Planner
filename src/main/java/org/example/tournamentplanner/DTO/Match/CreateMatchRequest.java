package org.example.tournamentplanner.DTO.Match;

public record CreateMatchRequest(
        Long tournamentId,
        Long homeTeamId,
        Long awayTeamId
) {}
