package org.example.tournamentplanner.Repository;

import org.example.tournamentplanner.Entities.Match;
import org.example.tournamentplanner.Entities.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface matchRepository extends JpaRepository<Match, Long> {

    List<Match> findByTournament_IdOrderByBracketRoundAscBracketPositionAsc(Long tournamentId);

    Optional<Match> findByTournament_IdAndBracketRoundAndBracketPosition(
            Long tournamentId, Integer bracketRound, Integer bracketPosition);

    List<Match> findByStatusAndConfirmDeadlineBefore(MatchStatus status, LocalDateTime time);
}