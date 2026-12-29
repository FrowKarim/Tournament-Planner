package org.example.tournamentplanner.Controller;

import lombok.RequiredArgsConstructor;
import org.example.tournamentplanner.Entities.Player;
import org.example.tournamentplanner.Repository.playerRepository;
import org.example.tournamentplanner.Security.JwtAuthenticationFilter;
import org.example.tournamentplanner.Security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final playerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${jwt.expiration-ms}")
    private long expirationInMilliseconds;

    @Value("${jwt.cookie-secure}")
    private boolean cookieSecure;

    public record RegisterRequest(String firstName, String lastName, String email, String password) {}
    public record LoginRequest(String email, String password) {}
    public record PlayerResponse(Long id, String firstName, String lastName, String email) {}

    @PostMapping("/register")
    public ResponseEntity<PlayerResponse> register(@RequestBody RegisterRequest request) {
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

        return responseWithCookie(player);
    }

    @PostMapping("/login")
    public ResponseEntity<PlayerResponse> login(@RequestBody LoginRequest request) {
        Player player = playerRepository.findByEmail(request.email()).orElse(null);

        if (player == null || player.getPassword() == null
                || !passwordEncoder.matches(request.password(), player.getPassword())) {
            return ResponseEntity.status(401).build();
        }

        return responseWithCookie(player);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        ResponseCookie expiredCookie = buildCookie("", Duration.ZERO);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, expiredCookie.toString())
                .build();
    }

    @GetMapping("/me")
    public ResponseEntity<PlayerResponse> me(Principal principal) {
        Long playerId = Long.valueOf(principal.getName());

        return playerRepository.findById(playerId)
                .map(player -> ResponseEntity.ok(toResponse(player)))
                .orElse(ResponseEntity.status(401).build());
    }

    private ResponseEntity<PlayerResponse> responseWithCookie(Player player) {
        String token = jwtService.generateToken(player.getId());
        ResponseCookie cookie = buildCookie(token, Duration.ofMillis(expirationInMilliseconds));

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(toResponse(player));
    }

    private ResponseCookie buildCookie(String value, Duration maxAge) {
        return ResponseCookie.from(JwtAuthenticationFilter.COOKIE_NAME, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
    }

    private PlayerResponse toResponse(Player player) {
        return new PlayerResponse(
                player.getId(),
                player.getFirstName(),
                player.getLastName(),
                player.getEmail());
    }
}