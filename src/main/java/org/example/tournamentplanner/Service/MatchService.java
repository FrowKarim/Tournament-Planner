package org.example.tournamentplanner.Service;

import jakarta.persistence.EntityNotFoundException;
import org.example.tournamentplanner.Entities.Match;
import org.example.tournamentplanner.Repository.matchRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MatchService {

    private final matchRepository matchRepository;
    private final SimpMessagingTemplate template;

    public MatchService(matchRepository repository, SimpMessagingTemplate template) {
        this.matchRepository = repository;
        this.template = template;
    }

    public Match createMatch() {
        Match match = new Match();
        match.setHomeScore(0);
        match.setAwayScore(0);
        match.setStartTime(LocalDateTime.now());

        Match saved = matchRepository.save(match);
        publish(saved);   // push to clients
        return saved;
    }

    public Match getMatch(Long matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new EntityNotFoundException("Match not found: " + matchId));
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
        publish(saved);   // push the new score to all clients
        return saved;
    }

    public void publish(Match match) {
        template.convertAndSend("/topic/matches", match);
    }
}