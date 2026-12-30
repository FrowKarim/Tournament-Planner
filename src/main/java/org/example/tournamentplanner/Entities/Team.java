package org.example.tournamentplanner.Entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.util.*;

@Entity
@Table(name = "teams")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private Boolean open; // open teams accept join requests

    // A team can be in several tournaments. Tournament.teams owns this link.
    @Builder.Default
    @ManyToMany(mappedBy = "teams")
    @JsonIgnore
    private List<Tournament> tournaments = new ArrayList<>();

    @ManyToOne
    @JoinColumn(name = "captain_id")
    private Player captain;



    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "team_players",
            joinColumns = @JoinColumn(name = "team_id"),
            inverseJoinColumns = @JoinColumn(name = "player_id")
    )
    private List<Player> players = new ArrayList<>();

    // Players waiting for the captain to accept them.
    @Builder.Default
    @ManyToMany
    @JoinTable(
            name = "team_join_requests",
            joinColumns = @JoinColumn(name = "team_id"),
            inverseJoinColumns = @JoinColumn(name = "player_id")
    )
    private List<Player> joinRequests = new ArrayList<>();
}
