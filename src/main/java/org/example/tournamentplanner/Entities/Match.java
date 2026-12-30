package org.example.tournamentplanner.Entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "matches")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime startTime;

    //Fetchtype lazy means that it doesn't load all neighboring entities. So in this case it doesn't load tournament
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "home_team_id")
    private Team homeTeam;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "away_team_id")
    private Team awayTeam;


    private Integer homeScore;
    private Integer awayScore;

    private Integer bracketRound;    // 1 = first round
    private Integer bracketPosition; // place inside the round, starting at 0

    @Enumerated(EnumType.STRING)
    private MatchStatus status;

    private Long reportedByTeamId;
    private LocalDateTime confirmDeadline;
}
