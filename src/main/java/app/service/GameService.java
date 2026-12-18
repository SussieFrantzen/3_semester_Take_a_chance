package app.service;

import app.dao.GameDAO;
import app.dao.PlayerDAO;
import app.dao.QuestionCardDAO;
import app.entities.CardDeck;
import app.entities.Dice;
import app.entities.FateCard;
import app.entities.Field;
import app.entities.Game;
import app.entities.Player;
import app.entities.QuestionCard;
import app.exeption.ApiException;
import app.utils.TransactionUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class GameService {

    private EntityManagerFactory emf;
    private MonkeyChallengeService monkeyService;
    private AgeGroupService ageGroupService;
    private Map<Long, Game> activeGames;
    private Dice dice;
    private Map<Long, Boolean> pendingCardActions;
    private QuestionAnswerService questionAnswerService;
    private Map<Long, QuestionCard> pendingQuestions;

    public GameService(
            EntityManagerFactory emf,
            MonkeyChallengeService monkeyService,
            QuestionAnswerService questionAnswerService
    ) {
        this.emf = emf;
        this.monkeyService = monkeyService;
        this.questionAnswerService = questionAnswerService;

        this.ageGroupService = new AgeGroupService();
        this.activeGames = new HashMap<>();
        this.dice = new Dice();
        this.pendingCardActions = new HashMap<>();
        this.pendingQuestions = new HashMap<>();
    }

    public synchronized Game getGame(Long gameId) {

        Game existingGame = activeGames.get(gameId);

        if (existingGame != null) {
            return existingGame;
        }

        EntityManager em = emf.createEntityManager();

        try {
            Game game = em.find(Game.class, gameId);

            if (game == null) {
                throw new ApiException(
                        404,
                        "Spillet blev ikke fundet."
                );
            }

            game.getPlayers().size();
            game.getGameBoard().getFields().size();

            if (game.getUser() != null) {
                game.getUser().getId();
            }

            CardDeck deck = game.getGameBoard().getCardDeck();

            if (deck != null) {
                deck.getFateCards().size();
                deck.getQuestionCards().size();
            }

            activeGames.put(gameId, game);

            return game;

        } finally {
            em.close();
        }
    }

    public synchronized TurnResult playGoOrBadLuck(
            Long gameId,
            Integer userId
    ) {

        Game game = getGameForUser(gameId, userId);

        if (pendingQuestions.containsKey(gameId)
                || pendingCardActions.getOrDefault(gameId, false)) {

            throw new ApiException(
                    409,
                    "Du skal afslutte den aktuelle korthandling først."
            );
        }

        if (monkeyService.isChallengeActive(gameId)) {
            throw new ApiException(
                    409,
                    "Abeudfordringen skal afsluttes først."
            );
        }

        Player player = game.getCurrentPlayer();

        boolean go = ThreadLocalRandom.current().nextBoolean();

        String outcome = go ? "GO" : "BAD LUCK";

        int movedFields = 0;
        boolean turnContinues = false;

        if (go) {
            game.setGoCount(game.getGoCount() + 1);

            if (game.getGoCount() == 1) {
                turnContinues = true;
            } else {
                movedFields = 2;
            }

        } else {
            if (game.getGoCount() == 1) {
                movedFields = 1;
            }
        }

        String landedFieldType = null;
        FateCard fateCard = null;
        QuestionCard questionCard = null;
        boolean challengeStarted = false;

        if (movedFields > 0) {

            moveForward(game, player, movedFields);

            landedFieldType = getCurrentFieldType(game, player);

            if ("FATEFIELD".equals(landedFieldType)) {

                CardDeck deck = game.getGameBoard().getCardDeck();

                if (deck == null) {
                    throw new IllegalStateException(
                            "Spillet mangler et CardDeck."
                    );
                }

                fateCard = deck.drawFateCard();

                if (fateCard == null) {
                    throw new IllegalStateException(
                            "Der er ingen FateCard i kortbunken."
                    );
                }

                if ("MONKEY_CHALLENGE".equalsIgnoreCase(
                        fateCard.getAction())) {

                    monkeyService.startChallenge(
                            game,
                            player,
                            dice
                    );

                    challengeStarted = true;
                }

            } else if ("QUESTIONFIELD".equals(landedFieldType)) {

                CardDeck deck = game.getGameBoard().getCardDeck();

                if (deck == null) {
                    throw new IllegalStateException(
                            "Spillet mangler en kortbunke."
                    );
                }

                String ageGroup =
                        ageGroupService.getAgeGroup(player.getAge());

                List<QuestionCard> matchingCards;

                EntityManager questionEm = emf.createEntityManager();

                try {
                    QuestionCardDAO questionDAO =
                            new QuestionCardDAO(questionEm);

                    matchingCards =
                            questionDAO.findByDeckAndAgeGroup(
                                    deck.getId(),
                                    ageGroup
                            );

                    matchingCards.forEach(
                            question -> question.getAnswers().size()
                    );

                } finally {
                    questionEm.close();
                }

                if (matchingCards.isEmpty()) {
                    throw new IllegalStateException(
                            "Der findes ingen spørgsmål til aldersgruppen "
                                    + ageGroup
                    );
                }

                int index = ThreadLocalRandom.current()
                        .nextInt(matchingCards.size());

                questionCard = matchingCards.get(index);

                if (questionCard == null) {
                    throw new IllegalStateException(
                            "Der findes ingen spørgsmål til aldersgruppen "
                                    + ageGroup
                    );
                }

                pendingQuestions.put(gameId, questionCard);

                if (questionCard.getAnswers().isEmpty()) {
                    throw new IllegalStateException(
                            "Spørgsmålskortet mangler korrekte svar."
                    );
                }
            }
        }

        boolean turnMustWait =
                turnContinues
                        || challengeStarted
                        || questionCard != null
                        || fateCard != null;

        if (questionCard != null || fateCard != null) {
            pendingCardActions.put(gameId, true);
        }

        if (!turnMustWait) {
            finishTurn(game);
            saveGame(game);
        }

        return new TurnResult(
                player.getName(),
                outcome,
                movedFields,
                player.getPosition(),
                landedFieldType,
                turnContinues,
                challengeStarted,
                fateCard,
                questionCard,
                turnMustWait
        );
    }

    private void moveForward(
            Game game,
            Player player,
            int amount
    ) {

        List<Field> fields = game.getGameBoard().getFields();

        if (fields.isEmpty()) {
            throw new IllegalStateException(
                    "Spillebanen har ingen felter."
            );
        }

        int newPosition = Math.min(
                player.getPosition() + amount,
                fields.size() - 1
        );

        player.setPosition(newPosition);
    }

    private String getCurrentFieldType(
            Game game,
            Player player
    ) {

        List<Field> fields = game.getGameBoard().getFields();

        int position = player.getPosition();

        if (position < 0 || position >= fields.size()) {
            throw new IllegalStateException(
                    "Spillerens position er uden for banen."
            );
        }

        return fields.get(position)
                .getType()
                .toUpperCase(Locale.ROOT);
    }

    public synchronized void completeMonkeyChallenge(
            Long gameId,
            Integer userId
    ) {

        Game game = getGameForUser(gameId, userId);

        if (!monkeyService.isChallengeActive(gameId)) {
            throw new IllegalStateException(
                    "Der er ingen aktiv abeudfordring."
            );
        }

        monkeyService.finishChallenge(gameId);

        finishTurn(game);
        saveGame(game);
    }

    public synchronized void completeCardAction(
            Long gameId,
            Integer userId
    ) {

        Game game = getGameForUser(gameId, userId);

        if (monkeyService.isChallengeActive(gameId)) {
            throw new IllegalStateException(
                    "Abeudfordringen er ikke færdig."
            );
        }

        if (pendingQuestions.containsKey(gameId)) {
            throw new ApiException(
                    409,
                    "Du skal besvare spørgsmålet først."
            );
        }

        if (!pendingCardActions.getOrDefault(gameId, false)) {
            throw new ApiException(
                    409,
                    "Der er ingen ventende kort-handling."
            );
        }

        pendingCardActions.remove(gameId);

        finishTurn(game);
        saveGame(game);
    }

    private void finishTurn(Game game) {
        game.endTurn();
        game.setGoCount(0);
    }

    private void saveGame(Game game) {

        EntityManager em = emf.createEntityManager();

        try {
            em.getTransaction().begin();

            em.merge(game);

            em.getTransaction().commit();

        } catch (RuntimeException e) {

            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }

            throw e;

        } finally {
            em.close();
        }
    }

    public synchronized Game getGameForUser(
            Long gameId,
            Integer userId
    ) {

        if (userId == null) {
            throw new ApiException(
                    401,
                    "Du skal være logget ind."
            );
        }

        Game game = getGame(gameId);

        if (game.getUser() == null
                || !userId.equals(game.getUser().getId())) {

            throw new ApiException(
                    403,
                    "Du har ikke adgang til dette spil."
            );
        }

        return game;
    }

    public synchronized AnswerResult submitQuestionAnswer(
            Long gameId,
            Integer userId,
            String playerAnswer
    ) {

        Game game = getGameForUser(gameId, userId);

        QuestionCard questionCard = pendingQuestions.get(gameId);

        if (questionCard == null) {
            throw new ApiException(
                    409,
                    "Der er ikke noget spørgsmål, der venter på et svar."
            );
        }

        if (!pendingCardActions.getOrDefault(gameId, false)) {
            throw new ApiException(
                    409,
                    "Der er ingen aktiv korthandling."
            );
        }

        if (playerAnswer == null || playerAnswer.isBlank()) {
            throw new ApiException(
                    400,
                    "Du skal indtaste et svar."
            );
        }

        Player player = game.getCurrentPlayer();

        AnswerResult result =
                questionAnswerService.checkAnswer(
                        player,
                        questionCard,
                        playerAnswer
                );

        pendingQuestions.remove(gameId);
        pendingCardActions.remove(gameId);

        finishTurn(game);
        saveGame(game);

        return result;
    }

    public void updateGameAndPlayer(
            Long gameId,
            Long playerId
    ) {

        try (EntityManager em = emf.createEntityManager()) {

            TransactionUtil.execute(em, () -> {

                GameDAO gameDAO = new GameDAO(em);
                PlayerDAO playerDAO = new PlayerDAO(em);

                Game game = gameDAO.findById(gameId);
                Player player = playerDAO.findById(playerId);

                if (game == null || player == null) {
                    throw new ApiException(
                            404,
                            "Spillet eller spilleren blev ikke fundet."
                    );
                }

                player.addPoints(3);
            });
        }
    }




    public List<Map<String, Object>> getGamesForUser(Integer userId) {
        if (userId == null) {
            throw new ApiException(401, "Du skal være logget ind.");
        }

        try (EntityManager em = emf.createEntityManager()) {
            List<Game> games = em.createQuery("""
                    SELECT DISTINCT g
                    FROM Game g
                    JOIN FETCH g.gameBoard gb
                    LEFT JOIN FETCH gb.gameName
                    LEFT JOIN FETCH g.players
                    WHERE g.user.id = :userId
                    ORDER BY g.id DESC
                    """, Game.class)
                    .setParameter("userId", userId)
                    .getResultList();

            List<Map<String, Object>> resultList = new ArrayList<>();

            for (Game game : games) {
                int totalFields = game.getGameBoard().getFields().size();
                int lastFieldIndex = totalFields > 0 ? totalFields - 1 : 20;

                boolean isFinished = game.getPlayers().stream()
                        .anyMatch(p -> p.getPosition() >= lastFieldIndex);

                Map<String, Object> gameMap = new LinkedHashMap<>();
                gameMap.put("id", game.getId());
                gameMap.put("gameBoardId", game.getGameBoard().getId());
                gameMap.put("boardName", game.getGameBoard().getBoardName());
                gameMap.put("subject", game.getGameBoard().getSubject());
                gameMap.put("gameName", game.getGameBoard().getGameName() != null
                        ? game.getGameBoard().getGameName().getName()
                        : "Spil");
                gameMap.put("currentPlayerIndex", game.getCurrentPlayerIndex());
                gameMap.put("totalFields", totalFields);
                gameMap.put("finished", isFinished);

                List<Map<String, Object>> playerList = new ArrayList<>();
                for (Player player : game.getPlayers()) {
                    Map<String, Object> playerMap = new LinkedHashMap<>();
                    playerMap.put("id", player.getId());
                    playerMap.put("name", player.getName());
                    playerMap.put("age", player.getAge());
                    playerMap.put("position", player.getPosition());
                    playerMap.put("points", player.getPoints());
                    playerList.add(playerMap);
                }

                gameMap.put("players", playerList);
                resultList.add(gameMap);
            }

            return resultList;
        }
    }

    public QuestionCard getPendingQuestion(Long gameId) {
        QuestionCard pending = pendingQuestions.get(gameId);
        if (pending != null) {
            return pending;
        }

        Game game = getGame(gameId);
        if (game.getActiveQuestionCardId() != null && !game.isQuestionAnswered()) {
            try (EntityManager em = emf.createEntityManager()) {
                QuestionCard card = em.find(QuestionCard.class, game.getActiveQuestionCardId());
                if (card != null) {
                    card.getAnswers().size();
                    pendingQuestions.put(gameId, card);
                    return card;
                }
            }
        }
        return null;
    }

    public synchronized void saveGameForUser(Long gameId, Integer userId) {
        Game game = getGameForUser(gameId, userId);

        // Gemmer eventuelt aktivt spørgsmål på spillet inden det gemmes i databasen
        QuestionCard pending = pendingQuestions.get(gameId);
        if (pending != null) {
            game.setActiveQuestionCardId(pending.getId());
            game.setQuestionAnswered(false);
        }

        saveGame(game);
    }





    public synchronized void deleteGameForUser(
            Long gameId,
            Integer userId
    ) {
        if (userId == null) {
            throw new ApiException(
                    401,
                    "Du skal være logget ind."
            );
        }

        try (EntityManager em = emf.createEntityManager()) {

            em.getTransaction().begin();

            try {
                // Kontrollerer at spillet tilhører brugeren
                Game game = em.createQuery("""
                    SELECT g FROM Game g
                    WHERE g.id = :gameId
                    AND g.user.id = :userId
                    """, Game.class)
                        .setParameter("gameId", gameId)
                        .setParameter("userId", userId)
                        .getResultStream()
                        .findFirst()
                        .orElseThrow(() -> new ApiException(
                                404,
                                "Spillet blev ikke fundet."
                        ));

                // Sørger for at spillerne er indlæst
                game.getPlayers().size();

                // Sletter spillet via DAO
                GameDAO gameDAO = new GameDAO(em);
                gameDAO.remove(gameId);

                // Gemmer sletningen i databasen
                em.getTransaction().commit();

                // Fjerner spillet fra hukommelsen
                activeGames.remove(gameId);
                pendingQuestions.remove(gameId);
                pendingCardActions.remove(gameId);

            } catch (RuntimeException e) {

                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }

                throw e;
            }
        }
    }




}