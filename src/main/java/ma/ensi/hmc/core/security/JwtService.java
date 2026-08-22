package ma.ensi.hmc.core.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import ma.ensi.hmc.modules.users.model.User;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class JwtService {

    // Secret Key (Khassha t-koun twila w complexe)
    private static final String SECRET_KEY = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    public String generateToken(User user) {
        return generateToken(new HashMap<>(), user);
    }

    public String generateToken(Map<String, Object> extraClaims, User user) {

        extraClaims.put("id", user.getId());
        extraClaims.put("firstName", user.getFirstName());
        extraClaims.put("lastName", user.getLastName());
        extraClaims.put("email", user.getEmail());
        extraClaims.put("role", user.getRole().name());

        return Jwts.builder()
                .claims(extraClaims) // T-bedlat mn setClaims l claims
                .subject(user.getEmail()) // T-bedlat mn setSubject l subject
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60 * 24)) // 24 Sa3a
                .signWith(getSignInKey()) // Ma bqach k-y-7taj SignatureAlgorithm.HS256 7it k-y-3rfha oṭomatiqiyan
                .compact();
    }

    private SecretKey getSignInKey() { // T-bedlat mn Key l SecretKey
        byte[] keyBytes = Decoders.BASE64.decode(SECRET_KEY);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}