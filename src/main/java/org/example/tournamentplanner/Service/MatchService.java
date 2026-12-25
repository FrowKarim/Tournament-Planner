
package org.example.tournamentplanner.Service;

import jakarta.persistence.EntityNotFoundException;
import org.example.tournamentplanner.DTO.Match.CreateMatchRequest;
import org.example.tournamentplanner.DTO.Match.MatchResponse;
import org.example.tournamentplanner.Entities.Match;
import org.example.tournamentplanner.Entities.Team;
import org.example.tournamentplanner.Entities.Tournament;
import org.example.tournamentplanner.Repository.matchRepository;
import org.example.tournamentplanner.Repository.teamRepository;
import org.example.tournamentplanner.Repository.tournamentRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MatchService {

    private final matchRepository matchRepository;
    private final teamRepository teamRepository;
    private final tournamentRepository tournamentRepository;
    private final SimpMessagingTemplate template;

    public MatchService(
            matchRepository matchRepository,
            teamRepository teamRepository,
            tournamentRepository tournamentRepository,
            SimpMessagingTemplate template
    ) {
        this.matchRepository = matchRepository;
        this.teamRepository = teamRepository;
        this.tournamentRepository = tournamentRepository;
        this.template = template;
    }

    public MatchResponse createMatch(CreateMatchRequest request) {

        Tournament tournament = tournamentRepository.findById(request.tournamentId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Tournament not found: " + request.tournamentId()
                ));

        List<Team> tournamentTeams =
                teamRepository.findAllByTournament_Id(request.tournamentId());

        Team homeTeam = tournamentTeams.stream()
                .filter(team -> team.getId().equals(request.homeTeamId()))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(
                        "Home team not found in tournament: " + request.homeTeamId()
                ));

        Team awayTeam = tournamentTeams.stream()
                .filter(team -> team.getId().equals(request.awayTeamId()))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(
                        "Away team not found in tournament: " + request.awayTeamId()
                ));

        if (homeTeam.getId().equals(awayTeam.getId())) {
            throw new IllegalArgumentException(
                    "Home and away teams must be different"
            );
        }

        Match match = new Match();
        match.setTournament(tournament);
        match.setHomeTeam(homeTeam);
        match.setAwayTeam(awayTeam);
        match.setHomeScore(0);
        match.setAwayScore(0);
        match.setStartTime(LocalDateTime.now());

        Match saved = matchRepository.save(match);

        publish(saved);

        return new MatchResponse(
                saved.getId(),
                saved.getStartTime(),
                tournament.getId(),
                homeTeam.getId(),
                homeTeam.getName(),
                awayTeam.getId(),
                awayTeam.getName(),
                saved.getHomeScore(),
                saved.getAwayScore()
        );
    }

    public Match getMatch(Long matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Match not found: " + matchId));
    }

    public List<Match> getAllMatches() {
        return matchRepository.findAll();
    }

    public Match addPoint(Long matchId, String team) {
        Match match = getMatch(matchId);

        if (team.equals("home")) {
            match.setHomeScore(match.getHomeScore() + 1);
        } else if (team.equals("away")) {
            match.setAwayScore(match.getAwayScore() + 1);
        } else {
            throw new IllegalArgumentException("Team must be 'home' or 'away'");
        }

        Match saved = matchRepository.save(match);
        publish(saved);
        return saved;
    }

    public void publish(Match match) {
        template.convertAndSend("/topic/matches", match);
    }
}
