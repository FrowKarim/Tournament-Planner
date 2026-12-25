package org.example.tournamentplanner.DTO.Match;

import java.time.LocalDateTime;

public record MatchResponse(
        Long id,
        LocalDateTime startTime,
        Long tournamentId,
        Long homeTeamId,
        String homeTeamName,
        Long awayTeamId,
        String awayTeamName,
        Integer homeScore,
        Integer awayScore
) {}
