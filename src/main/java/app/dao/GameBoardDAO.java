
package app.dao;

import app.entities.GameBoard;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

public class GameBoardDAO {

    private final EntityManager em;

    public GameBoardDAO(EntityManager em) {
        this.em = em;
    }

    public GameBoard create(GameBoard board) {
        em.persist(board);
        return board;
    }

    public Optional<GameBoard> findById(Long id) {
        return Optional.ofNullable(
                em.find(GameBoard.class, id)
        );
    }

    public List<GameBoard> findAll() {
        return em.createQuery(
                "SELECT b FROM GameBoard b ORDER BY b.id",
                GameBoard.class
        ).getResultList();
    }

    public GameBoard update(GameBoard board) {
        return em.merge(board);
    }

    public void remove(Long id) {
        GameBoard board = em.find(GameBoard.class, id);

        if (board != null) {
            em.remove(board);
        }
    }


    public List<GameBoard> findByGameNameId(Long gameNameId) {
        return em.createQuery("""
                        SELECT b
                        FROM GameBoard b
                        JOIN FETCH b.gameName
                        WHERE b.gameName.id = :gameNameId
                        ORDER BY b.id
                        """, GameBoard.class)
                .setParameter("gameNameId", gameNameId)
                .getResultList();
    }

}
