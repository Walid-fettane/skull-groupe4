package fr.miage.skull.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;
import java.util.Optional;

public class JwtService {

    private final SecretKey cle;
    private final long expirationMs;

    public JwtService(String secretKeyBase64, long expirationMs) {
        this.cle = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKeyBase64));
        this.expirationMs = expirationMs;
    }

    public String generateToken(String email, Long idJoueur, List<String> roles) {
        return Jwts.builder()
                .subject(email)
                .claim("idJoueur", idJoueur)
                .claim("roles", roles)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(cle)
                .compact();
    }

    public Optional<Claims> lireClaims(String token) {
        try {
            return Optional.of(Jwts.parser().verifyWith(cle).build().parseSignedClaims(token).getPayload());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public boolean isTokenValid(String token) {
        return lireClaims(token).isPresent();
    }

    public Long extraireIdJoueur(Claims claims) {
        Number id = claims.get("idJoueur", Number.class);
        return id == null ? null : id.longValue();
    }

    @SuppressWarnings("unchecked")
    public List<String> extraireRoles(Claims claims) {
        List<String> roles = claims.get("roles", List.class);
        return roles == null ? List.of() : roles;
    }
}
