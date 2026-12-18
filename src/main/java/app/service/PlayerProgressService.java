
package app.service;

import app.config.HibernateConfig;
import app.entities.Player;
import app.exeption.ApiException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

public class PlayerProgressService {

    private final EntityManagerFactory emf =
            HibernateConfig.getEntityManagerFactory();

    public void markAsPlayed(Long gameId, Long playerId) {

        try (EntityManager em = emf.createEntityManager()) {

            em.getTransaction().begin();

            try {
                Player player = em.createQuery(
                                "SELECT p FROM Player p " +
                                        "WHERE p.id = :playerId " +
                                        "AND p.game.id = :gameId",
                                Player.class
                        )
                        .setParameter("playerId", playerId)
                        .setParameter("gameId", gameId)
                        .getResultStream()
                        .findFirst()
                        .orElseThrow(() -> new ApiException(
                                404,
                                "Spilleren blev ikke fundet i spillet."
                        ));

                player.setHasPlayedBefore(true);

                em.getTransaction().commit();

            } catch (RuntimeException e) {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                throw e;
            }
        }
    }

    public boolean hasPlayedBefore(Long gameId, Long playerId) {

        try (EntityManager em = emf.createEntityManager()) {

            Long count = em.createQuery(
                            "SELECT COUNT(p) FROM Player p " +
                                    "WHERE p.id = :playerId " +
                                    "AND p.game.id = :gameId " +
                                    "AND p.hasPlayedBefore = true",
                            Long.class
                    )
                    .setParameter("playerId", playerId)
                    .setParameter("gameId", gameId)
                    .getSingleResult();

            return count > 0;
        }
    }
}
