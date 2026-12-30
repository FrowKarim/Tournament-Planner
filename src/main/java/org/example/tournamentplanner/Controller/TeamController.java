package org.example.tournamentplanner.Controller;
import org.example.tournamentplanner.Entities.Team;
import org.example.tournamentplanner.Service.TeamService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
public class TeamController
{

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @GetMapping("/{id}")
    public Team getTeamByID(@PathVariable Long id)
    {
        return teamService.getTeam(id);
    }

    @GetMapping
    public List<Team> getAllTeams() {return teamService.getAllTeams();}

    @PostMapping
    public Team create(Authentication authentication, @RequestBody Team team) {
        return teamService.createTeam(Long.valueOf(authentication.getName()), team);
    }

    @PostMapping("/{teamId}/requests")
    public Team requestToJoin(@PathVariable Long teamId, Authentication authentication) {
        return teamService.requestToJoin(teamId, Long.valueOf(authentication.getName()));
    }

    @DeleteMapping("/{teamId}/requests/{playerId}")
    public Team declineRequest(@PathVariable Long teamId, @PathVariable Long playerId,
                               Authentication authentication) {
        return teamService.declineRequest(teamId, playerId, Long.valueOf(authentication.getName()));
    }

    @PostMapping("/{teamId}/players/{playerId}")
    public Team addPlayer(@PathVariable Long teamId, @PathVariable Long playerId,
                          Authentication authentication) {
        return teamService.addPlayer(teamId, playerId, Long.valueOf(authentication.getName()));
    }

    @DeleteMapping("/{teamId}/players/{playerId}")
    public Team removePlayer(@PathVariable Long teamId, @PathVariable Long playerId,
                             Authentication authentication) {
        return teamService.removePlayer(teamId, playerId, Long.valueOf(authentication.getName()));
    }

}
