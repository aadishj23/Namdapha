package com.example.namdapha_backend.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwt;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey signKey ;

    // The key must be the same on every instance and across restarts, otherwise issued tokens stop working
    public JwtService(@Value("${JWT_SECRET}") String secret){
        byte[] keyBytes = secret.trim().getBytes(StandardCharsets.UTF_8) ;
        if(keyBytes.length < 32){
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters long") ;
        }
        this.signKey = new SecretKeySpec(keyBytes, "HmacSHA256") ;
    }


    public String generateToken(String email){
        return Jwts.builder()
                .setSubject(email)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 1000*60*60))
                .signWith(signKey,SignatureAlgorithm.HS256)
                .compact();
    }

    public String getEmailFromToken(String token){
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(signKey)
                .build()
                .parseClaimsJws(token)
                .getBody() ;

        return claims.getSubject() ;
    }

    public boolean isTokenValid(String token){
        try{
            Jwts.parserBuilder().setSigningKey(signKey).build().parseClaimsJws(token) ;
            return true ;
        }
        catch (Exception e){
            return false ;
        }
    }
}
