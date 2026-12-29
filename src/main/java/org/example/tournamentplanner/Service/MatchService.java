package org.example.tournamentplanner.Service;

import lombok.RequiredArgsConstructor;
import org.example.tournamentplanner.DTO.Match.BracketMatch;
import org.example.tournamentplanner.Entities.*;
import org.example.tournamentplanner.Repository.matchRepository;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchService {

    private static final int CONFIRM_MINUTES = 10;

    private final matchRepository matchRepository;
    private final SimpMessagingTemplate template;

    public Match getMatch(Long matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> fail(HttpStatus.NOT_FOUND, "Match not found"));
    }

    public List<Match> getAllMatches() {
        return matchRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<BracketMatch> getBracket(Long tournamentId) {
        return matchRepository.findByTournament_IdOrderByBracketRoundAscBracketPositionAsc(tournamentId)
                .stream()
                .filter(match -> match.getBracketRound() != null)
                .map(this::toBracketMatch)
                .toList();
    }

    // Single elimination. Some teams skip round 1 if the count is not 2, 4, 8, ...
    @Transactional
    public void generateBracket(Tournament tournament) {
        List<Team> teams = new ArrayList<>(tournament.getTeams());
        Collections.shuffle(teams);

        int size = 2;
        int rounds = 1;
        while (size < teams.size()) {
            size = size * 2;
            rounds++;
        }

        // Create all matches empty first, so winners have somewhere to go.
        List<Match> firstRound = new ArrayList<>();
        for (int round = 1; round <= rounds; round++) {
            for (int position = 0; position < size >> round; position++) {
                Match match = matchRepository.save(Match.builder()
                        .tournament(tournament)
                        .bracketRound(round)
                        .bracketPosition(position)
                        .homeScore(0)
                        .awayScore(0)
                        .status(MatchStatus.PENDING)
                        .startTime(LocalDateTime.now())
                        .build());
                if (round == 1) {
                    firstRound.add(match);
                }
            }
        }

        int byes = size - teams.size();
        int nextTeam = 0;
        for (Match match : firstRound) {
            match.setHomeTeam(teams.get(nextTeam++));
            if (match.getBracketPosition() < byes) {
                match.setStatus(MatchStatus.CONFIRMED);
                advance(match, match.getHomeTeam());
            } else {
                match.setAwayTeam(teams.get(nextTeam++));
            }
        }
    }

    @Transactional
    public BracketMatch submitScore(Long matchId, Long playerId, int homeScore, int awayScore) {
        Match match = getPlayableMatch(matchId);
        Tournament tournament = match.getTournament();
        validateScore(tournament, homeScore, awayScore);

        boolean isHomeCaptain = isCaptain(match.getHomeTeam(), playerId);
        boolean isAwayCaptain = isCaptain(match.getAwayTeam(), playerId);
        boolean isCaptain = isHomeCaptain || isAwayCaptain;
        boolean selfReporting = Boolean.TRUE.equals(tournament.getSelfReporting());
        boolean disputed = match.getStatus() == MatchStatus.DISPUTED;

        boolean decidesAsOrganizer = isOrganizer(tournament, playerId)
                && (!isCaptain || !selfReporting || disputed);

        if (!decidesAsOrganizer) {
            if (!selfReporting) {
                throw fail(HttpStatus.FORBIDDEN, "Only the organizer can enter scores");
            }
            if (!isCaptain) {
                throw fail(HttpStatus.FORBIDDEN, "Only team captains can submit scores");
            }
            if (match.getStatus() != MatchStatus.PENDING) {
                throw fail(HttpStatus.CONFLICT, "A score was already submitted");
            }
        }

        match.setHomeScore(homeScore);
        match.setAwayScore(awayScore);

        if (decidesAsOrganizer) {
            confirm(match);
        } else {
            match.setStatus(MatchStatus.REPORTED);
            match.setReportedByTeamId(isHomeCaptain ? match.getHomeTeam().getId() : match.getAwayTeam().getId());
            match.setConfirmDeadline(LocalDateTime.now().plusMinutes(CONFIRM_MINUTES));
            publish(match);
        }
        return toBracketMatch(match);
    }

    @Transactional
    public BracketMatch confirmScore(Long matchId, Long playerId) {
        Match match = getPlayableMatch(matchId);
        requireOpponentCaptain(match, playerId);
        confirm(match);
        return toBracketMatch(match);
    }

    @Transactional
    public BracketMatch rejectScore(Long matchId, Long playerId) {
        Match match = getPlayableMatch(matchId);
        requireOpponentCaptain(match, playerId);
        match.setStatus(MatchStatus.DISPUTED);
        match.setConfirmDeadline(null);
        publish(match);
        return toBracketMatch(match);
    }

    @Transactional
    public void confirmExpired() {
        matchRepository.findByStatusAndConfirmDeadlineBefore(MatchStatus.REPORTED, LocalDateTime.now())
                .stream()
                .filter(match -> match.getTournament().getStatus() == TournamentStatus.STARTED)
                .forEach(this::confirm);
    }

    private void confirm(Match match) {
        match.setStatus(MatchStatus.CONFIRMED);
        match.setConfirmDeadline(null);
        Team winner = match.getHomeScore() > match.getAwayScore() ? match.getHomeTeam() : match.getAwayTeam();
        advance(match, winner);
        publish(match);
    }

    // Puts the winner into the next round. The final has no next match.
    private void advance(Match match, Team winner) {
        matchRepository.findByTournament_IdAndBracketRoundAndBracketPosition(
                        match.getTournament().getId(),
                        match.getBracketRound() + 1,
                        match.getBracketPosition() / 2)
                .ifPresent(next -> {
                    if (match.getBracketPosition() % 2 == 0) {
                        next.setHomeTeam(winner);
                    } else {
                        next.setAwayTeam(winner);
                    }
                });
    }

    private Match getPlayableMatch(Long matchId) {
        Match match = getMatch(matchId);
        if (match.getTournament().getStatus() != TournamentStatus.STARTED) {
            throw fail(HttpStatus.CONFLICT, "Tournament is not in progress");
        }
        if (match.getBracketRound() == null || match.getHomeTeam() == null || match.getAwayTeam() == null) {
            throw fail(HttpStatus.CONFLICT, "Match is not ready to be played");
        }
        if (match.getStatus() == MatchStatus.CONFIRMED) {
            throw fail(HttpStatus.CONFLICT, "Match is already finished");
        }
        return match;
    }

    private void requireOpponentCaptain(Match match, Long playerId) {
        if (match.getStatus() != MatchStatus.REPORTED) {
            throw fail(HttpStatus.CONFLICT, "There is no score to confirm");
        }
        Team opponent = match.getReportedByTeamId().equals(match.getHomeTeam().getId())
                ? match.getAwayTeam()
                : match.getHomeTeam();
        if (!isCaptain(opponent, playerId)) {
            throw fail(HttpStatus.FORBIDDEN, "Only the opposing captain can do this");
        }
    }

    private void validateScore(Tournament tournament, int homeScore, int awayScore) {
        Integer firstTo = tournament.getFirstTo();
        if (firstTo == null
                || Math.max(homeScore, awayScore) != firstTo
                || Math.min(homeScore, awayScore) < 0
                || homeScore == awayScore) {
            throw fail(HttpStatus.BAD_REQUEST, "The winner needs exactly " + firstTo + " and the loser less");
        }
    }

    private boolean isCaptain(Team team, Long playerId) {
        return team.getCaptain() != null && team.getCaptain().getId().equals(playerId);
    }

    private boolean isOrganizer(Tournament tournament, Long playerId) {
        return tournament.getOrganizer() != null && tournament.getOrganizer().getId().equals(playerId);
    }

    private BracketMatch toBracketMatch(Match match) {
        Team home = match.getHomeTeam();
        Team away = match.getAwayTeam();
        Long secondsLeft = match.getConfirmDeadline() == null ? null
                : Math.max(0, Duration.between(LocalDateTime.now(), match.getConfirmDeadline()).toSeconds());

        return new BracketMatch(
                match.getId(),
                match.getBracketRound(),
                match.getBracketPosition(),
                home == null ? null : home.getId(),
                home == null ? null : home.getName(),
                home == null || home.getCaptain() == null ? null : home.getCaptain().getId(),
                away == null ? null : away.getId(),
                away == null ? null : away.getName(),
                away == null || away.getCaptain() == null ? null : away.getCaptain().getId(),
                match.getHomeScore(),
                match.getAwayScore(),
                match.getStatus(),
                match.getReportedByTeamId(),
                secondsLeft);
    }

    public void publish(Match match) {
        template.convertAndSend("/topic/matches", toBracketMatch(match));
    }

    private ResponseStatusException fail(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}