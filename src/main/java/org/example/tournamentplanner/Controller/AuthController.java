package org.example.tournamentplanner.Controller;

import lombok.RequiredArgsConstructor;
import org.example.tournamentplanner.Entities.Player;
import org.example.tournamentplanner.Repository.playerRepository;
import org.example.tournamentplanner.Security.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final playerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public record RegisterRequest(String firstName, String lastName, String email, String password) {}
    public record LoginRequest(String email, String password) {}
    public record AuthResponse(String token) {}

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        if (playerRepository.existsByEmail(request.email())) {
            return ResponseEntity.status(409).build();
        }

        Player player = Player.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .build();
        playerRepository.save(player);

        return ResponseEntity.ok(new AuthResponse(jwtService.generateToken(player.getEmail())));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        Player player = playerRepository.findByEmail(request.email()).orElse(null);

        if (player == null || player.getPassword() == null
                || !passwordEncoder.matches(request.password(), player.getPassword())) {
            return ResponseEntity.status(401).build();
        }

        return ResponseEntity.ok(new AuthResponse(jwtService.generateToken(player.getEmail())));
    }
}