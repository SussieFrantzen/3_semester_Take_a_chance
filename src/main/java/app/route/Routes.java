
package app.route;

import app.dao.CardDeckDAO;
import app.dao.QuestionCardDAO;
import app.service.GameCreationService;
import app.service.GameService;
import app.service.PlayerProgressService;
import app.service.GameSelectionService;
import app.service.OpenAiQuestionCardService;

import io.javalin.apibuilder.EndpointGroup;

import static io.javalin.apibuilder.ApiBuilder.*;

public class Routes {

    private GameRoute gameRoute;

    private UserRoute userRoute = new UserRoute();
    private DiceRoute diceRoute = new DiceRoute();
    private CoinRoute coinRoute = new CoinRoute();

    private GameSelectionRoute gameSelectionRoute;
    private QuestionCardRoute questionCardRoute;

    public Routes(
            GameSelectionService gameSelectionService,
            GameCreationService gameCreationService,
            GameService gameService,
            PlayerProgressService playerProgressService,
            QuestionCardDAO questionCardDAO,
            CardDeckDAO cardDeckDAO,
            OpenAiQuestionCardService openAiService
    ) {

        gameRoute = new GameRoute(
                gameCreationService,
                gameService,
                playerProgressService
        );

        gameSelectionRoute =
                new GameSelectionRoute(gameSelectionService);

        questionCardRoute = new QuestionCardRoute(
                questionCardDAO,
                cardDeckDAO,
                openAiService
        );
    }

    public EndpointGroup getRoutes() {

        return () -> {

            path("/games", gameRoute.getRoutes());

            path("/users", userRoute.getRoutes());

            path("/dice", diceRoute.getRoutes());

            path("/coin", coinRoute.getRoutes());

            path("/game-selection",
                    gameSelectionRoute.getRoutes());

            path("/question-cards",
                    questionCardRoute.getRoutes());
        };
    }
}
