package org.example.tournamentplanner.Service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class MatchTimerService {

    private final MatchService matchService;

    // Every 10 seconds: accept scores the opponent did not answer in time.
    @Scheduled(fixedRate = 10000)
    public void confirmExpiredScores() {
        matchService.confirmExpired();
    }
}