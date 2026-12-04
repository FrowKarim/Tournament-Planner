package org.example.tournamentplanner.Controller;

import org.example.tournamentplanner.Entities.Match;
import org.example.tournamentplanner.Service.MatchService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/match")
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
}