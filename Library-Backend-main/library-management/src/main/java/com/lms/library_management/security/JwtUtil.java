package com.lms.library_management.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {

    // Read secret key from application.properties
    @Value("${jwt.secret}")
    private String secret;

    // Read expiration from application.properties
    @Value("${jwt.expiration}")
    private long expiration;

    // Convert secret string to cryptographic Key object
    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    // GENERATE TOKEN
    public String generateToken(String username, String role) {
        return Jwts.builder()
                .setSubject(username)        // who is this token for
                .claim("role", role)         // store role inside token
                .setIssuedAt(new Date())     // when token was created
                .setExpiration(new Date(System.currentTimeMillis() + expiration)) // when expires
                .signWith(getSigningKey(), SignatureAlgorithm.HS256) // sign with secret
                .compact();                  // build the token string
    }

    // EXTRACT USERNAME FROM TOKEN
    public String extractUsername(String token) {
        return getClaims(token).getSubject();
    }

    // EXTRACT ROLE FROM TOKEN
    public String extractRole(String token) {
        return getClaims(token).get("role", String.class);
    }

    // VALIDATE TOKEN
    public boolean validateToken(String token) {
        try {
            getClaims(token); // if this works → token is valid
            return true;
        } catch (Exception e) {
            return false; // expired or tampered → invalid
        }
    }

    // GET ALL DATA FROM TOKEN
    private Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey()) // use same secret to verify
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}