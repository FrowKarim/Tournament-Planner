package org.example.tournamentplanner.Repository;

import org.example.tournamentplanner.Entities.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface playerRepository extends JpaRepository<Player, Long> {
    Optional<Player> findByEmail(String email);
    boolean existsByEmail(String email);

}