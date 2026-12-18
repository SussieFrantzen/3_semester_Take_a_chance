
package app.dao;

import app.entities.Game;
import app.entities.GameName;
import jakarta.persistence.EntityManager;

import java.util.List;

public class GameDAO {

    private final EntityManager em;

    public GameDAO(EntityManager em) {
        this.em = em;
    }

    public Game create(Game game) {
        em.persist(game);
        return game;
    }

    public Game findById(Long id) {
        return em.find(Game.class, id);
    }

    public List<Game> findAll() {
        return em.createQuery(
                "SELECT g FROM Game g",
                Game.class
        ).getResultList();
    }

    public Game update(Game game) {
        return em.merge(game);
    }


    // Sletter en spilinstans
    public void remove(Long id) {
        Game game = findById(id);

        if (game != null) {
            em.remove(game);
        }
    }

    public List<GameName> findAllWithCardDeck() {
        return em.createQuery("""
                SELECT DISTINCT gn
                FROM GameName gn
                JOIN FETCH gn.cardDeck
                ORDER BY gn.id
                """, GameName.class)
                .getResultList();
    }
}
