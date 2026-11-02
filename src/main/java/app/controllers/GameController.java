package app.controllers;

import app.entities.Game;
import app.service.GameCreationService;
import app.service.GameService;
import app.dtos.CreateGameRequest;
import app.exeption.ApiException;
import app.service.PlayerProgressService;
import app.service.TurnResult;

import io.javalin.http.Handler;
import io.javalin.http.HttpStatus;
import io.javalin.http.Context;

import java.util.Map;

public class GameController {

    private final GameCreationService gameCreationService =
            new GameCreationService();

    private final GameService gameService =
            new GameService();

    private final PlayerProgressService playerProgressService =
            new PlayerProgressService();


    // Opret et nyt spil
    public Handler createGame = ctx -> {
        try {
            Integer userId = ctx.sessionAttribute("userId");

            if (userId == null) {
                throw new ApiException(401, "Du skal være logget ind.");
            }

            CreateGameRequest request =
                    ctx.bodyAsClass(CreateGameRequest.class);

            Game createdGame =
                    gameCreationService.createGame(userId, request);

            Map<String, Object> response = Map.of(
                    "id", createdGame.getId(),
                    "gameBoardId", createdGame.getGameBoard().getId(),
                    "boardName", createdGame.getGameBoard().getBoardName(),
                    "currentPlayerIndex",
                    createdGame.getCurrentPlayerIndex(),
                    "players", createdGame.getPlayers().stream()
                            .map(player -> Map.of(
                                    "id", player.getId(),
                                    "name", player.getName(),
                                    "age", player.getAge(),
                                    "position", player.getPosition(),
                                    "points", player.getPoints()
                            ))
                            .toList()
            );

            ctx.status(HttpStatus.CREATED).json(response);

        } catch (ApiException e) {
            handleApiException(ctx, e);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .json(Map.of(
                            "error",
                            "Oprettelsen af spillet blev afbrudt."
                    ));

        } catch (Exception e) {
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .json(Map.of("error", "Kunne ikke oprette spillet."));
        }
    };


    // Hent et eksisterende spil
    public Handler getGame = ctx -> {
        try {
            Long gameId = parseGameId(ctx);

            Integer userId = ctx.sessionAttribute("userId");

            if (userId == null) {
                throw new ApiException(401, "Du skal være logget ind.");
            }

            Game game = gameService.getGameForUser(gameId, userId);

            ctx.json(game);

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    // Udfør en spillers tur
    public Handler playTurn = ctx -> {
        try {
            Long gameId = parseGameId(ctx);

            Integer userId = ctx.sessionAttribute("userId");

            if (userId == null) {
                throw new ApiException(401, "Du skal være logget ind.");
            }

            TurnResult result =
                    gameService.playGoOrBadLuck(gameId, userId);

            ctx.json(result);

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    // Afslut en abeudfordring
    public Handler completeMonkeyChallenge = ctx -> {
        try {
            Long gameId = parseGameId(ctx);

            Integer userId = ctx.sessionAttribute("userId");

            if (userId == null) {
                throw new ApiException(401, "Du skal være logget ind.");
            }

            gameService.completeMonkeyChallenge(gameId, userId);

            ctx.status(HttpStatus.NO_CONTENT);

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    // Afslut en korthandling
    public Handler completeCardAction = ctx -> {
        try {
            Long gameId = parseGameId(ctx);

            Integer userId = ctx.sessionAttribute("userId");

            if (userId == null) {
                throw new ApiException(401, "Du skal være logget ind.");
            }

            gameService.completeCardAction(gameId, userId);

            ctx.status(HttpStatus.NO_CONTENT);

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    // Registrer at en spiller har spillet
    public Handler markPlayerAsPlayed = ctx -> {
        try {
            Long gameId = parseGameId(ctx);

            Integer sessionUserId = ctx.sessionAttribute("userId");

            if (sessionUserId == null) {
                throw new ApiException(401, "Du skal være logget ind.");
            }

            Integer requestedUserId = parseUserId(ctx);

            gameService.getGameForUser(gameId, sessionUserId);

            playerProgressService.markAsPlayed(
                    gameId,
                    requestedUserId
            );

            ctx.status(HttpStatus.NO_CONTENT);

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    // Undersøg om en spiller har spillet før
    public Handler checkPlayerHasPlayed = ctx -> {
        try {
            Long gameId = parseGameId(ctx);

            Integer sessionUserId = ctx.sessionAttribute("userId");

            if (sessionUserId == null) {
                throw new ApiException(401, "Du skal være logget ind.");
            }

            Integer requestedUserId = parseUserId(ctx);

            gameService.getGameForUser(gameId, sessionUserId);

            boolean hasPlayed =
                    playerProgressService.hasPlayedBefore(
                            gameId,
                            requestedUserId
                    );

            ctx.json(Map.of("hasPlayedBefore", hasPlayed));

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    private void handleApiException(Context ctx, ApiException e) {
        ctx.status(e.getCode())
                .json(Map.of("error", e.getMessage()));
    }


    private Long parseGameId(Context ctx) {
        try {
            return Long.parseLong(ctx.pathParam("gameId"));

        } catch (NumberFormatException e) {
            throw new ApiException(400, "Ugyldigt spil-ID.");
        }
    }


    // Henter og kontrollerer spillerens ID
    private Integer parseUserId(Context ctx) {
        try {
            return Integer.parseInt(ctx.pathParam("userId"));

        } catch (NumberFormatException e) {
            throw new ApiException(400, "Ugyldigt bruger-ID.");
        }
    }
}
