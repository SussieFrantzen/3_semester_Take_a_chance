package app.controllers;
import app.dtos.FieldDTO;
import app.dtos.UserDTO;
import app.entities.Game;
import app.service.GameCreationService;
import app.service.GameService;
import app.dtos.CreateGameRequest;
import app.exeption.ApiException;
import app.service.PlayerProgressService;
import app.service.TurnResult;
import app.service.AnswerResult;

import io.javalin.http.Handler;
import io.javalin.http.HttpStatus;
import io.javalin.http.Context;
//import app.service.MonkeyChallengeService;
//import app.service.DrawResult;


import java.util.List;
import java.util.Map;

public class GameController {

    private GameCreationService gameCreationService;
    private GameService gameService;
    private PlayerProgressService playerProgressService;
    // private MonkeyChallengeService monkeyChallengeService;


    public GameController(
            GameCreationService gameCreationService,
            GameService gameService,
            PlayerProgressService playerProgressService//,
            //  MonkeyChallengeService monkeyChallengeService
    ) {
        this.gameCreationService = gameCreationService;
        this.gameService = gameService;
        this.playerProgressService = playerProgressService;
        // this.monkeyChallengeService = monkeyChallengeService;
    }


    // Opret et nyt spil
    public Handler createGame = ctx -> {
        try {
            Integer userId = getAuthenticatedUserId(ctx);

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
                            .map(player -> {
                                Map<String, Object> playerMap = new java.util.HashMap<>();

                                playerMap.put("id", player.getId());
                                playerMap.put("name", player.getName());
                                playerMap.put("age", player.getAge());
                                playerMap.put("position", player.getPosition());
                                playerMap.put("points", player.getPoints());
                                playerMap.put("pieceId", player.getPieceId());
                                playerMap.put("shieldOfDestiny", player.isShieldOfDestiny());

                                return playerMap;
                            })
                            .toList()
            );

            ctx.status(HttpStatus.CREATED).json(response);

        } catch (ApiException e) {
            handleApiException(ctx, e);

        } catch (Exception e) {
            e.printStackTrace();

            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .json(Map.of(
                            "error",
                            "Kunne ikke oprette spillet."
                    ));
        }
    };

    public Handler getMyGames = ctx -> {
        try {
            Integer userId = getAuthenticatedUserId(ctx);
            ctx.json(gameService.getGamesForUser(userId));
        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    public Handler getGame = ctx -> {
        try {
            Long gameId = parseGameId(ctx);
            Integer userId = getAuthenticatedUserId(ctx);

            Game game = gameService.getGameForUser(gameId, userId);

            Map<String, Object> response = new java.util.HashMap<>();
            response.put("id", game.getId());
            response.put("gameBoardId", game.getGameBoard().getId());
            response.put("boardName", game.getGameBoard().getBoardName());
            response.put("currentPlayerIndex", game.getCurrentPlayerIndex());
            response.put("activeQuestionCard", gameService.getPendingQuestion(gameId));
            response.put("totalFields", game.getGameBoard().getFields().size());
            response.put("fields",
                    game.getGameBoard().getFields().stream()
                            .map(field -> new FieldDTO(
                                    field.getId(),
                                    field.getType(),
                                    field.getXcoordinate(),
                                    field.getYcoordinate()
                            ))
                            .toList()
            );
            response.put("players", game.getPlayers().stream()
                    .map(player -> {
                        Map<String, Object> playerMap = new java.util.HashMap<>();

                        playerMap.put("id", player.getId());
                        playerMap.put("name", player.getName());
                        playerMap.put("age", player.getAge());
                        playerMap.put("position", player.getPosition());
                        playerMap.put("points", player.getPoints());
                        playerMap.put("pieceId", player.getPieceId());
                        playerMap.put("shieldOfDestiny", player.isShieldOfDestiny());

                        return playerMap;
                    })
                    .toList()
            );

            ctx.json(response);

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };

    // Udfør en spillers tur
    public Handler playTurn = ctx -> {
        try {
            Long gameId = parseGameId(ctx);
            Integer userId = getAuthenticatedUserId(ctx); // Rettet til JWT!

            TurnResult result = gameService.playGoOrBadLuck(gameId, userId);

            ctx.json(result);

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    // Afslut en abeudfordring
    public Handler completeMonkeyChallenge = ctx -> {
        try {
            Long gameId = parseGameId(ctx);

            Integer userId = getAuthenticatedUserId(ctx);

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

            Integer userId = getAuthenticatedUserId(ctx);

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
            Integer sessionUserId = getAuthenticatedUserId(ctx);
            Long playerId = parsePlayerId(ctx);

            gameService.getGameForUser(gameId, sessionUserId);

            playerProgressService.markAsPlayed(
                    gameId,
                    playerId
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
            Integer sessionUserId = getAuthenticatedUserId(ctx);
            Long playerId = parsePlayerId(ctx);

            gameService.getGameForUser(gameId, sessionUserId);

            boolean hasPlayed =
                    playerProgressService.hasPlayedBefore(
                            gameId,
                            playerId
                    );

            ctx.json(Map.of("hasPlayedBefore", hasPlayed));

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    // Besvar et spørgsmål
    public Handler submitQuestionAnswer = ctx -> {
        try {
            Long gameId = parseGameId(ctx);

            Integer userId = getAuthenticatedUserId(ctx);

            SubmitAnswerRequest request =
                    ctx.bodyAsClass(SubmitAnswerRequest.class);

            if (request == null
                    || request.playerAnswer == null
                    || request.playerAnswer.isBlank()) {

                throw new ApiException(
                        400,
                        "Du skal indtaste et svar."
                );
            }

            AnswerResult result =
                    gameService.submitQuestionAnswer(
                            gameId,
                            userId,
                            request.playerAnswer
                    );

            ctx.json(result);

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    // Request-model til spillerens svar
    public static class SubmitAnswerRequest {
        public String playerAnswer;
    }


    // Hent autentificeret bruger fra JWT-filterets context attribute
    private Integer getAuthenticatedUserId(Context ctx) {

        UserDTO user = ctx.attribute("user");

        if (user == null || user.getId() == null) {
            throw new ApiException(
                    401,
                    "Du skal være logget ind."
            );
        }

        return user.getId();
    }


    // Hent bruger-ID fra session
    private Integer getSessionUserId(Context ctx) {

        Integer userId = ctx.sessionAttribute("userId");

        if (userId == null) {
            throw new ApiException(
                    401,
                    "Du skal være logget ind."
            );
        }

        return userId;
    }


    private void handleApiException(Context ctx, ApiException e) {
        ctx.status(e.getCode())
                .json(Map.of("error", e.getMessage()));
    }


    private Long parseGameId(Context ctx) {
        try {
            return Long.parseLong(ctx.pathParam("gameId"));

        } catch (NumberFormatException | NullPointerException e) {
            throw new ApiException(400, "Ugyldigt spil-ID.");
        }
    }


    private Long parsePlayerId(Context ctx) {
        try {
            return Long.parseLong(ctx.pathParam("playerId"));

        } catch (NumberFormatException | NullPointerException e) {
            throw new ApiException(400, "Ugyldigt spiller-ID.");
        }
    }

    public Handler saveGame = ctx -> {
        try {
            Long gameId = parseGameId(ctx);
            Integer userId = getAuthenticatedUserId(ctx);

            gameService.saveGameForUser(gameId, userId);
            ctx.status(HttpStatus.NO_CONTENT);
        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };


    // Slet et brugeroprettet spil
    public Handler deleteGame = ctx -> {
        try {
            Long gameId = parseGameId(ctx);
            Integer userId = getAuthenticatedUserId(ctx);

            gameService.deleteGameForUser(gameId, userId);

            ctx.status(HttpStatus.NO_CONTENT);

        } catch (ApiException e) {
            handleApiException(ctx, e);
        }
    };

}