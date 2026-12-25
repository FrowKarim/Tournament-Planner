
package org.example.tournamentplanner.Controller;

import org.example.tournamentplanner.DTO.Match.CreateMatchRequest;
import org.example.tournamentplanner.DTO.Match.MatchResponse;
import org.example.tournamentplanner.Entities.Match;
import org.example.tournamentplanner.Service.MatchService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/match")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping
    public Match getMatch(@RequestParam Long matchID) {
        return matchService.getMatch(matchID);
    }

    @GetMapping("/all")
    public List<Match> getAllMatches() {
        return matchService.getAllMatches();
    }

    @PostMapping
    public MatchResponse createMatch(@RequestBody CreateMatchRequest request) {
        return matchService.createMatch(request);
    }
}
