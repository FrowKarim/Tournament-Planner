package org.example.tournamentplanner.Controller;

import org.example.tournamentplanner.Service.MatchService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.stereotype.Controller;

@Controller
public class MatchSocketController {

    private final MatchService matchService;

    public MatchSocketController(MatchService matchService) {
        this.matchService = matchService;
    }

    // client sends to /app/match/{matchId}/score/{team}  (team = home or away)
    @MessageMapping("/match/{matchId}/score/{team}")
    public void addPoint(@DestinationVariable Long matchId,
                         @DestinationVariable String team) {
        matchService.addPoint(matchId, team);
    }
}