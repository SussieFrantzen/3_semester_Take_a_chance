
package app.dao;

import app.entities.QuestionCard;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

public class QuestionCardDAO {

    private final EntityManager em;

    public QuestionCardDAO(EntityManager em) {
        this.em = em;
    }

    public QuestionCard create(QuestionCard card) {
        em.persist(card);
        return card;
    }

    public Optional<QuestionCard> findById(Long id) {
        return Optional.ofNullable(
                em.find(QuestionCard.class, id)
        );
    }

    public List<QuestionCard> findAll() {
        return em.createQuery(
                "SELECT q FROM QuestionCard q ORDER BY q.id",
                QuestionCard.class
        ).getResultList();
    }

    public QuestionCard update(QuestionCard card) {
        return em.merge(card);
    }

    public void remove(Long id) {
        QuestionCard card = em.find(QuestionCard.class, id);

        if (card != null) {
            em.remove(card);
        }
    }

    public List<QuestionCard> findByDeckAndAgeGroup(
            Long deckId,
            String ageGroup
    ) {
        return em.createQuery("""
            SELECT DISTINCT q
            FROM QuestionCard q
            LEFT JOIN FETCH q.answers
            WHERE q.cardDeck.id = :deckId
              AND q.ageGroup = :ageGroup
            ORDER BY q.id
            """, QuestionCard.class)
                .setParameter("deckId", deckId)
                .setParameter("ageGroup", ageGroup)
                .getResultList();
    }

    public Optional<QuestionCard> findByFingerprint(
            String fingerprint
    ) {
        return em.createQuery("""
                SELECT q
                FROM QuestionCard q
                WHERE q.fingerprint = :fingerprint
                """, QuestionCard.class)
                .setParameter("fingerprint", fingerprint)
                .getResultStream()
                .findFirst();
    }

    public List<QuestionCard> findBySubjectAndAgeGroup(
            String subject,
            String ageGroup
    ) {
        return em.createQuery("""
                SELECT q
                FROM QuestionCard q
                WHERE q.subject = :subject
                  AND q.ageGroup = :ageGroup
                ORDER BY q.id
                """, QuestionCard.class)
                .setParameter("subject", subject)
                .setParameter("ageGroup", ageGroup)
                .getResultList();
    }

    public boolean saveIfNotExists(QuestionCard card) {

        Long count = em.createQuery("""
                SELECT COUNT(q)
                FROM QuestionCard q
                WHERE q.fingerprint = :fingerprint
                """, Long.class)
                .setParameter(
                        "fingerprint",
                        card.getFingerprint()
                )
                .getSingleResult();

        if (count > 0) {
            return false;
        }

        em.persist(card);
        return true;
    }
}
