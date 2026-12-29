package org.example.tournamentplanner.Controller;

import org.example.tournamentplanner.Entities.Team;
import org.example.tournamentplanner.Entities.Tournament;
import org.example.tournamentplanner.Service.TournamentService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tournaments")
public class TournamentController
{

    private final TournamentService tournamentService;

    public TournamentController(TournamentService tournamentService) {
        this.tournamentService = tournamentService;
    }

    @GetMapping("/{id}")
    public Tournament getTournamentbyID(@PathVariable Long id)
    {
        return tournamentService.getTournament(id);
    }

    @GetMapping
    public List<Tournament> getAllTournaments() {
        return tournamentService.getAllTournaments();
    }

    @PostMapping
    public Tournament create(Authentication authentication, @RequestBody Tournament tournament) {
        return tournamentService.createTournament(currentPlayerId(authentication), tournament);
    }

    @DeleteMapping("/{id}")
    public void deleteTournament(@PathVariable Long id, Authentication authentication) {
        tournamentService.deleteTournament(id, currentPlayerId(authentication));
    }

    @PutMapping("/{id}")
    public Tournament update(@PathVariable Long id, Authentication authentication, @RequestBody Tournament tournament) {
        return tournamentService.updateTournament(id, currentPlayerId(authentication), tournament);
    }

    @PostMapping("/{id}/start")
    public Tournament start(@PathVariable Long id, Authentication authentication) {
        return tournamentService.startTournament(id, currentPlayerId(authentication));
    }

    @PostMapping("/{id}/finish")
    public Tournament finish(@PathVariable Long id, Authentication authentication) {
        return tournamentService.finishTournament(id, currentPlayerId(authentication));
    }

    @PostMapping("/{id}/teams/{teamId}")
    public Team addTeam(@PathVariable Long id, @PathVariable Long teamId, Authentication authentication) {
        return tournamentService.addTeam(id, teamId, currentPlayerId(authentication));
    }

    @DeleteMapping("/{id}/teams/{teamId}")
    public void removeTeam(@PathVariable Long id, @PathVariable Long teamId, Authentication authentication) {
        tournamentService.removeTeam(id, teamId, currentPlayerId(authentication));
    }

    // The JWT filter stores the ID of the logged in player.
    private Long currentPlayerId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }

}