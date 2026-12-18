
package app.dao;

import app.entities.GameName;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

public class GameNameDAO {

    private final EntityManager em;

    public GameNameDAO(EntityManager em) {
        this.em = em;
    }

    public Optional<GameName> findById(Long id) {
        return Optional.ofNullable(
                em.find(GameName.class, id)
        );
    }

    public List<GameName> findAll() {
        return em.createQuery(
                "SELECT g FROM GameName g ORDER BY g.id",
                GameName.class
        ).getResultList();
    }

    public List<GameName> findAllWithCardDeck() {
        return em.createQuery("""
                SELECT DISTINCT g
                FROM GameName g
                JOIN FETCH g.cardDeck
                ORDER BY g.id
                """, GameName.class)
                .getResultList();
    }
}
