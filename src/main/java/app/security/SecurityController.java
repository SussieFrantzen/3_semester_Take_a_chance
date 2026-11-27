
package app.security;

import app.dtos.UserDTO;
import app.exeption.ApiException;
import app.service.UserService;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import io.javalin.http.Context;
import io.javalin.http.UnauthorizedResponse;

public class SecurityController {

    private final UserService userService;

    public SecurityController() {
        this.userService = new UserService();
    }

    public SecurityController(UserService userService) {
        this.userService = userService;
    }

    public UserDTO authenticate(Context ctx) {

        String authHeader =
                ctx.header("Authorization");

        if (authHeader == null ||
                !authHeader.startsWith("Bearer ")) {
            throw new UnauthorizedResponse(
                    "Du skal være logget ind."
            );
        }

        String token = authHeader.substring(7);

        try {
            DecodedJWT decodedJWT =
                    JwtUtil.validateToken(token);

            Integer userId =
                    decodedJWT.getClaim("userId").asInt();

            if (userId == null) {
                throw new UnauthorizedResponse(
                        "Ugyldig token."
                );
            }

            return userService.getUserById(userId);

        } catch (JWTVerificationException |
                 IllegalArgumentException e) {

            throw new UnauthorizedResponse(
                    "Din token er ugyldig eller udløbet."
            );

        } catch (ApiException e) {

            if (e.getCode() == 404) {
                throw new UnauthorizedResponse(
                        "Brugeren findes ikke længere."
                );
            }

            throw e;
        }
    }
}
