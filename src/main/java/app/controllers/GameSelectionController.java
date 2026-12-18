package app.controllers;

import app.dtos.GameBoardDTO;
import app.dtos.GameNameDTO;
import app.entities.GameName;
import app.entities.GameBoard;
import app.service.GameSelectionService;
import io.javalin.http.Context;

import java.util.List;
import java.util.Map;

public class GameSelectionController {

    private final GameSelectionService service;

    public GameSelectionController(GameSelectionService service) {
        this.service = service;
    }

    public void getGameNames(Context ctx) {

        List<GameNameDTO> games =
                service.findAllWithCardDeck()
                        .stream()
                        .map(game -> new GameNameDTO(
                                game.getId(),
                                game.getName()
                        ))
                        .toList();

        ctx.json(games);
    }

    public void getGameBoards(Context ctx) {

        Long gameNameId;

        try {
            gameNameId = Long.parseLong(
                    ctx.queryParam("gameNameId")
            );
        } catch (NumberFormatException |
                 NullPointerException e) {

            ctx.status(400).json(
                    Map.of("error",
                            "Et gyldigt gameNameId er påkrævet.")
            );
            return;
        }

        GameName gameName =
                service.findGameNameById(gameNameId).orElse(null);

        if (gameName == null) {
            ctx.status(404).json(
                    Map.of("error", "Spillet blev ikke fundet.")
            );
            return;
        }

        List<GameBoardDTO> result =
                service.findBoardsByGameNameId(gameNameId)
                        .stream()
                        .map(board -> new GameBoardDTO(
                                board.getId(),
                                board.getBoardName(),
                                board.getSubject(),
                                board.getBoardLength().name(),
                                board.getGameName().getId(),
                                board.getGameName().getName()
                        ))
                        .toList();

        ctx.json(result);
    }
}