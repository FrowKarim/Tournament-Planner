package org.example.tournamentplanner.Repository;

import org.example.tournamentplanner.Entities.Team;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface teamRepository extends JpaRepository<Team, Long> {

    List<Team> findAllByTournament_Id(Long tournamentId);
}
