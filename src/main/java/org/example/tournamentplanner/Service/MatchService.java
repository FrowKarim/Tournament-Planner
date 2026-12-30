package org.example.tournamentplanner.Service;

import lombok.RequiredArgsConstructor;
import org.example.tournamentplanner.DTO.Match.BracketMatch;
import org.example.tournamentplanner.Entities.*;
import org.example.tournamentplanner.Repository.matchRepository;
import org.springframework.http.HttpStatus;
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
    private final TournamentNotifierService notifier;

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

    // Creates every match of the tournament at once.
    @Transactional
    public void generateBracket(Tournament tournament) {
        List<Team> teams = new ArrayList<>(tournament.getTeams());
        Collections.shuffle(teams);

        // A bracket has room for 2, 4, 8, 16... teams. Find the first size that fits.
        int bracketSize = 2;
        int numberOfRounds = 1;
        while (bracketSize < teams.size()) {
            bracketSize = bracketSize * 2;
            numberOfRounds = numberOfRounds + 1;
        }

        createEmptyMatches(tournament, bracketSize, numberOfRounds);
        fillFirstRound(tournament, teams, bracketSize);
    }

    // Each round has half as many matches as the round before it.
    private void createEmptyMatches(Tournament tournament, int bracketSize, int numberOfRounds) {
        int matchesInRound = bracketSize / 2;

        for (int round = 1; round <= numberOfRounds; round++) {
            for (int position = 0; position < matchesInRound; position++) {
                Match match = new Match();
                match.setTournament(tournament);
                match.setBracketRound(round);
                match.setBracketPosition(position);
                match.setHomeScore(0);
                match.setAwayScore(0);
                match.setStatus(MatchStatus.PENDING);
                match.setStartTime(LocalDateTime.now());
                matchRepository.save(match);
            }
            matchesInRound = matchesInRound / 2;
        }
    }

    // Puts the teams in round 1. If there are empty spots,
    // the first matches get one team that goes straight to round 2.
    private void fillFirstRound(Tournament tournament, List<Team> teams, int bracketSize) {
        int matchesInFirstRound = bracketSize / 2;
        int emptySpots = bracketSize - teams.size();
        int nextTeam = 0;

        for (int position = 0; position < matchesInFirstRound; position++) {
            Match match = findMatch(tournament, 1, position);

            match.setHomeTeam(teams.get(nextTeam));
            nextTeam++;

            if (position < emptySpots) {
                match.setStatus(MatchStatus.CONFIRMED); // no opponent
                moveToNextRound(match, match.getHomeTeam());
            } else {
                match.setAwayTeam(teams.get(nextTeam));
                nextTeam++;
            }
        }
    }

    // Gives null if there is no such match.
    private Match findMatch(Tournament tournament, int round, int position) {
        return matchRepository
                .findByTournament_IdAndBracketRoundAndBracketPosition(tournament.getId(), round, position)
                .orElse(null);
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

        if (match.getHomeScore() > match.getAwayScore()) {
            moveToNextRound(match, match.getHomeTeam());
        } else {
            moveToNextRound(match, match.getAwayTeam());
        }

        publish(match);
    }

    // Matches 0 and 1 feed match 0 of the next round, matches 2 and 3 feed match 1, and so on.
    private void moveToNextRound(Match match, Team winner) {
        int nextRound = match.getBracketRound() + 1;
        int nextPosition = match.getBracketPosition() / 2; // 0,1 -> 0 and 2,3 -> 1

        Match nextMatch = findMatch(match.getTournament(), nextRound, nextPosition);
        if (nextMatch == null) {
            return; // this was the final
        }

        // Even positions play at home, odd positions play away.
        if (match.getBracketPosition() % 2 == 0) {
            nextMatch.setHomeTeam(winner);
        } else {
            nextMatch.setAwayTeam(winner);
        }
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

    // Turns a Match into the data the front-end needs.
    private BracketMatch toBracketMatch(Match match) {
        // A match in a later round may not have its teams yet, so these can stay empty.
        Long homeTeamId = null;
        String homeTeamName = null;
        Long homeCaptainId = null;
        Team home = match.getHomeTeam();
        if (home != null) {
            homeTeamId = home.getId();
            homeTeamName = home.getName();
            homeCaptainId = getCaptainId(home);
        }

        Long awayTeamId = null;
        String awayTeamName = null;
        Long awayCaptainId = null;
        Team away = match.getAwayTeam();
        if (away != null) {
            awayTeamId = away.getId();
            awayTeamName = away.getName();
            awayCaptainId = getCaptainId(away);
        }

        return new BracketMatch(
                match.getId(),
                match.getBracketRound(),
                match.getBracketPosition(),
                homeTeamId,
                homeTeamName,
                homeCaptainId,
                awayTeamId,
                awayTeamName,
                awayCaptainId,
                match.getHomeScore(),
                match.getAwayScore(),
                match.getStatus(),
                match.getReportedByTeamId(),
                getSecondsLeft(match));
    }

    private Long getCaptainId(Team team) {
        if (team.getCaptain() == null) {
            return null;
        }
        return team.getCaptain().getId();
    }

    // Time left to confirm a score. Null if no score is waiting.
    private Long getSecondsLeft(Match match) {
        if (match.getConfirmDeadline() == null) {
            return null;
        }

        long seconds = Duration.between(LocalDateTime.now(), match.getConfirmDeadline()).toSeconds();
        if (seconds < 0) {
            return 0L;
        }
        return seconds;
    }

    private void publish(Match match) {
        notifier.notifyChanged(match.getTournament().getId());
    }

    private ResponseStatusException fail(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}
