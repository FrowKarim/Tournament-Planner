package org.example.tournamentplanner.Service;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@RequiredArgsConstructor
public class TournamentNotifierService {

    private final SimpMessagingTemplate template;

    // Tells open pages to reload, but only after the change is saved in the database.
    public void notifyChanged(Long tournamentId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            send(tournamentId);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                send(tournamentId);
            }
        });
    }

    private void send(Long tournamentId) {
        template.convertAndSend("/topic/tournaments/" + tournamentId, tournamentId);
    }
}