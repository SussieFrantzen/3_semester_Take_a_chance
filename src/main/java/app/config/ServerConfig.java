
package app.config;

import app.dao.CardDeckDAO;
import app.dao.QuestionCardDAO;
import app.dtos.Message;
import app.exeption.ApiException;
import app.route.Routes;
import app.security.AccessController;
import app.service.*;

import io.javalin.Javalin;
import io.javalin.http.UnauthorizedResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

public class ServerConfig {

    private Routes routes;

    private EntityManagerFactory emf;

    public ServerConfig() {

        // Database
        emf = HibernateConfig.getEntityManagerFactory();

        // Opret services ét centralt sted
        GameSelectionService gameSelectionService =
                new GameSelectionService(emf);

        GameCreationService gameCreationService =
                new GameCreationService(emf);

        MonkeyChallengeService monkeyChallengeService =
                MonkeyChallengeService.getInstance();

        QuestionAnswerService questionAnswerService =
                new QuestionAnswerService();

        GameService gameService = new GameService(
                emf,
                monkeyChallengeService,
                questionAnswerService
        );

        PlayerProgressService playerProgressService =
                new PlayerProgressService();

        // DAO'er
        EntityManager questionEntityManager =
                emf.createEntityManager();

        QuestionCardDAO questionCardDAO =
                new QuestionCardDAO(questionEntityManager);

        EntityManager deckEntityManager =
                emf.createEntityManager();

        CardDeckDAO cardDeckDAO =
                new CardDeckDAO(deckEntityManager);

        // OpenAI-service
        OpenAiQuestionCardService openAiService =
                new OpenAiQuestionCardService(questionCardDAO);

        // Saml alle routes
        routes = new Routes(
                gameSelectionService,
                gameCreationService,
                gameService,
                playerProgressService,
                questionCardDAO,
                cardDeckDAO,
                openAiService
        );
    }

    public Javalin createServer() {

        AccessController accessController =
                new AccessController();

        Javalin app = Javalin.create(config -> {

            config.bundledPlugins.enableCors(cors -> {
                cors.addRule(rule ->
                        rule.allowHost("http://localhost:7070")
                );
            });

            config.router.mount(router -> {
                router.beforeMatched(
                        accessController::accessHandler
                );
            }).apiBuilder(routes.getRoutes());
        });

        app.exception(ApiException.class, (e, ctx) -> {
            ctx.status(e.getCode())
                    .json(new Message(
                            e.getCode(),
                            e.getMessage()
                    ));
        });

        app.exception(UnauthorizedResponse.class, (e, ctx) -> {
            ctx.status(401)
                    .json(new Message(401, e.getMessage()));
        });

        app.exception(Exception.class, (e, ctx) -> {

            System.err.println(
                    "FEJL I REQUEST: "
                            + ctx.method()
                            + " "
                            + ctx.path()
            );

            e.printStackTrace();

            ctx.status(500).json(
                    new Message(500, "Intern serverfejl")
            );
        });

        return app;
    }
}
