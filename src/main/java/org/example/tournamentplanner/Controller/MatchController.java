package org.example.tournamentplanner.Controller;

import org.example.tournamentplanner.DTO.Match.BracketMatch;
import org.example.tournamentplanner.Entities.Match;
import org.example.tournamentplanner.Service.MatchService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/match")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    public record ScoreRequest(int homeScore, int awayScore) {}

    @GetMapping
    public Match getMatch(@RequestParam Long matchID) {
        return matchService.getMatch(matchID);
    }

    @GetMapping("/all")
    public List<Match> getAllMatches() {
        return matchService.getAllMatches();
    }

    @GetMapping("/tournament/{tournamentId}")
    public List<BracketMatch> getBracket(@PathVariable Long tournamentId) {
        return matchService.getBracket(tournamentId);
    }

    @PostMapping("/{id}/score")
    public BracketMatch submit(@PathVariable Long id, @RequestBody ScoreRequest score, Authentication authentication) {
        return matchService.submitScore(id, Long.valueOf(authentication.getName()),
                score.homeScore(), score.awayScore());
    }

    @PostMapping("/{id}/confirm")
    public BracketMatch confirm(@PathVariable Long id, Authentication authentication) {
        return matchService.confirmScore(id, Long.valueOf(authentication.getName()));
    }

    @PostMapping("/{id}/reject")
    public BracketMatch reject(@PathVariable Long id, Authentication authentication) {
        return matchService.rejectScore(id, Long.valueOf(authentication.getName()));
    }
}
