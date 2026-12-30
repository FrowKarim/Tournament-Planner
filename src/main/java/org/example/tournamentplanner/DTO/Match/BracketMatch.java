package org.example.tournamentplanner.DTO.Match;

import org.example.tournamentplanner.Entities.MatchStatus;

public record BracketMatch(
        Long id,
        Integer round,
        Integer position,
        Long homeTeamId,
        String homeTeamName,
        Long homeCaptainId,
        Long awayTeamId,
        String awayTeamName,
        Long awayCaptainId,
        Integer homeScore,
        Integer awayScore,
        MatchStatus status,
        Long reportedByTeamId,
        Long secondsLeft
) {}
