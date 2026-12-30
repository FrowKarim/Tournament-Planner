package org.example.tournamentplanner.Controller;

import lombok.RequiredArgsConstructor;
import org.example.tournamentplanner.Entities.Player;
import org.example.tournamentplanner.Service.TeamService;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/api/teams/{teamId}/messages")
@RequiredArgsConstructor
public class TeamChatController {

    public record MessageRequest(String text) {}
    public record ChatMessage(String sender, String text) {}

    private final TeamService teamService;
    private final SimpMessagingTemplate template;

    // Kept in memory only: the chat is empty again after a restart.
    private final Map<Long, List<ChatMessage>> messages = new ConcurrentHashMap<>();

    @GetMapping
    public List<ChatMessage> getMessages(@PathVariable Long teamId, Authentication authentication) {
        requireMember(teamId, authentication);
        return messages.getOrDefault(teamId, List.of());
    }

    @PostMapping
    public void send(@PathVariable Long teamId, @RequestBody MessageRequest request,
                     Authentication authentication) {
        Player sender = requireMember(teamId, authentication);

        if (request.text() == null || request.text().isBlank() || request.text().length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Messages must be 1 to 500 characters");
        }

        List<ChatMessage> chat = messages.computeIfAbsent(teamId, id -> new CopyOnWriteArrayList<>());
        chat.add(new ChatMessage(sender.getFirstName() + " " + sender.getLastName(), request.text()));
        if (chat.size() > 50) {
            chat.remove(0); // only keep the last 50
        }

        // Tell open chats to reload.
        template.convertAndSend("/topic/teams/" + teamId, teamId);
    }

    private Player requireMember(Long teamId, Authentication authentication) {
        Long playerId = Long.valueOf(authentication.getName());

        return teamService.getTeam(teamId).getPlayers().stream()
                .filter(player -> player.getId().equals(playerId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Only team members can chat"));
    }
}
