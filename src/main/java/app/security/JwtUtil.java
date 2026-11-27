
package app.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.auth0.jwt.interfaces.JWTVerifier;

import java.util.Date;

public class JwtUtil {

    // Hemmelig nøgle til at signere og verificere tokens.
    // Skal senere flyttes til en environment variable.
    private static final String SECRET =
            System.getenv("JWT_SECRET") != null
                    ? System.getenv("JWT_SECRET")
                    : "development-secret-change-this-key-123456789";

    private static final Algorithm ALGORITHM =
            Algorithm.HMAC256(SECRET);

    private static final long EXPIRATION_TIME =
            1000L * 60 * 60; // 1 time

    private static final String ISSUER = "take-a-chance";

    // Opretter en JWT-token
    public static String generateToken(
            Integer userId,
            String username,
            String role
    ) {

        Date now = new Date();

        Date expiration = new Date(
                now.getTime() + EXPIRATION_TIME
        );

        return JWT.create()
                .withIssuer(ISSUER)
                .withSubject(String.valueOf(userId))
                .withClaim("userId", userId)
                .withClaim("username", username)
                .withClaim("roles", role)
                .withIssuedAt(now)
                .withExpiresAt(expiration)
                .sign(ALGORITHM);
    }

    // Kontrollerer og dekoder en JWT-token
    public static DecodedJWT validateToken(String token) {

        JWTVerifier verifier = JWT.require(ALGORITHM)
                .withIssuer(ISSUER)
                .build();

        return verifier.verify(token);
    }
}
