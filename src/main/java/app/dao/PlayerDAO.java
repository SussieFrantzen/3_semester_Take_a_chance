
package app.dao;

import app.entities.Player;
import jakarta.persistence.EntityManager;

import java.util.List;

public class PlayerDAO {

    private final EntityManager em;

    public PlayerDAO(EntityManager em) {
        this.em = em;
    }

    public Player create(Player player) {
        em.persist(player);
        return player;
    }

    public Player findById(Long id) {
        return em.find(Player.class, id);
    }

    public List<Player> findAll() {
        return em.createQuery(
                "SELECT p FROM Player p",
                Player.class
        ).getResultList();
    }

    public Player update(Player player) {
        return em.merge(player);
    }

    public void remove(Long id) {
        Player player = findById(id);

        if (player != null) {
            em.remove(player);
        }
    }
}
