package org.example.tournamentplanner.Security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationInMilliseconds;

    public JwtService(@Value("${jwt.secret}") String secret,
                      @Value("${jwt.expiration-ms}") long expirationInMilliseconds) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationInMilliseconds = expirationInMilliseconds;
    }

    public String generateToken(Long playerId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationInMilliseconds);

        return Jwts.builder()
                .subject(String.valueOf(playerId))
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(signingKey)
                .compact();
    }

    // throws JwtException if the token is invalid or expired,
    // NumberFormatException if it does not contain an ID
    public Long extractPlayerId(String token) {
        String subject = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();

        return Long.valueOf(subject);
    }
}