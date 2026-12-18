
package app.route;

import app.controllers.GameController;
import app.security.Role;
import app.service.GameCreationService;
import app.service.GameService;
import app.service.PlayerProgressService;
import io.javalin.apibuilder.EndpointGroup;

import static io.javalin.apibuilder.ApiBuilder.*;

public class GameRoute {

    private GameController gameController;

    public GameRoute(
            GameCreationService gameCreationService,
            GameService gameService,
            PlayerProgressService playerProgressService
    ) {

        this.gameController = new GameController(
                gameCreationService,
                gameService,
                playerProgressService
        );
    }

    public EndpointGroup getRoutes() {
        return () -> {

            post("/", gameController.createGame,
                    Role.AUTHENTICATED);

            get("/", gameController.getMyGames, Role.AUTHENTICATED);

            get("/{gameId}", gameController.getGame,
                    Role.AUTHENTICATED);

            post("/{gameId}/turn",
                    gameController.playTurn,
                    Role.AUTHENTICATED);

            post("/{gameId}/save", gameController.saveGame, Role.AUTHENTICATED);

            post("/{gameId}/question/answer",
                    gameController.submitQuestionAnswer,
                    Role.AUTHENTICATED);

            post("/{gameId}/monkey-challenge/complete",
                    gameController.completeMonkeyChallenge,
                    Role.AUTHENTICATED);

            post("/{gameId}/card-action/complete",
                    gameController.completeCardAction,
                    Role.AUTHENTICATED);

            post(
                    "/{gameId}/players/{playerId}/played",
                    gameController.markPlayerAsPlayed,
                    Role.AUTHENTICATED
            );

            get(
                    "/{gameId}/players/{playerId}/played",
                    gameController.checkPlayerHasPlayed,
                    Role.AUTHENTICATED
            );

            delete("/{gameId}", gameController.deleteGame,
                    Role.AUTHENTICATED);
        };
    }
}
