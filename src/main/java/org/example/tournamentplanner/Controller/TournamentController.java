package org.example.tournamentplanner.Controller;

import org.example.tournamentplanner.Entities.Team;
import org.example.tournamentplanner.Entities.Tournament;
import org.example.tournamentplanner.Repository.tournamentRepository;
import org.example.tournamentplanner.Service.TournamentService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tournaments")
public class TournamentController
{

    private final TournamentService tournamentService;
    private final tournamentRepository tournamentRepository;

    public TournamentController(TournamentService tournamentService, tournamentRepository tournamentRepository) {
        this.tournamentService = tournamentService;
        this.tournamentRepository = tournamentRepository;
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
    public Tournament create(@RequestParam Long playerId, @RequestBody Tournament tournament) {
        return tournamentService.createTournament(playerId, tournament);
    }


    @DeleteMapping("/{id}")
    public void deleteTournament(@PathVariable Long id, @RequestParam Long requesterId) {
        tournamentService.deleteTournament(id, requesterId);
    }

    @PutMapping("/{id}")
    public Tournament update(@PathVariable Long id, @RequestParam Long requesterId, @RequestBody Tournament tournament) {
        return tournamentService.updateTournament(id, requesterId, tournament);
    }

    @PostMapping("/{id}/teams/{teamId}")
    public Team addTeam(@PathVariable Long id, @PathVariable Long teamId, @RequestParam Long requesterId) {
        return tournamentService.addTeam(id, teamId, requesterId);
    }

    @DeleteMapping("/{id}/teams/{teamId}")
    public void removeTeam(@PathVariable Long id, @PathVariable Long teamId, @RequestParam Long requesterId) {
        tournamentService.removeTeam(id, teamId, requesterId);
    }

}