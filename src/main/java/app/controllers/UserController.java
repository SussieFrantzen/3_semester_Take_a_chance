package app.controllers;

import app.dtos.UserDTO;
import app.exeption.ApiException;
import app.security.JwtUtil;
import app.service.UserService;
import io.javalin.http.Context;

public class UserController {

    private final UserService userService;

    public UserController() {
        this.userService = new UserService();
    }

    public UserController(UserService userService) {
        this.userService = userService;
    }

    public void createUser(Context ctx) {
        CreateUserRequest request =
                ctx.bodyAsClass(CreateUserRequest.class);

        UserDTO user = userService.createUser(
                request.username,
                request.password,
                request.email
        );

        ctx.status(201).json(user);
    }

    public void login(Context ctx) {

        LoginRequest request =
                ctx.bodyAsClass(LoginRequest.class);

        UserDTO user = userService.login(
                request.email,
                request.password
        );

        String token = JwtUtil.generateToken(
                user.getId(),
                user.getUsername(),
                "USER"
        );

        ctx.json(new LoginResponse(token, user));
    }

    public static class LoginResponse {

        public String token;
        public UserDTO user;

        public LoginResponse(String token, UserDTO user) {
            this.token = token;
            this.user = user;
        }
    }


    public void logout(Context ctx) {
        ctx.status(204);
    }

    public void getCurrentUser(Context ctx) {

        UserDTO user = ctx.attribute("user");

        if (user == null) {
            throw new ApiException(
                    401,
                    "Du skal være logget ind"
            );
        }

        ctx.json(user);
    }

    public void updateAge(Context ctx) {

        UserDTO user = ctx.attribute("user");

        if (user == null) {
            throw new ApiException(
                    401,
                    "Du skal være logget ind."
            );
        }

        UpdateAgeRequest request =
                ctx.bodyAsClass(UpdateAgeRequest.class);

        UserDTO updatedUser = userService.updateAge(
                user.getId(),
                request.age
        );

        ctx.json(updatedUser);
    }



    public static class LoginRequest {
        public String email;
        public String password;
    }

    public static class CreateUserRequest {
        public String username;
        public String password;
        public String email;
    }

    public static class UpdateAgeRequest {
        public Integer age;
    }
}