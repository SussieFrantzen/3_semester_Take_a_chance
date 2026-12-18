
package app.dao;

import app.entities.CardDeck;
import jakarta.persistence.EntityManager;

import java.util.List;

public class CardDeckDAO {

    private final EntityManager em;

    public CardDeckDAO(EntityManager em) {
        this.em = em;
    }

    public CardDeck create(CardDeck cardDeck) {
        em.persist(cardDeck);
        return cardDeck;
    }

    public CardDeck findById(Long id) {
        return em.find(CardDeck.class, id);
    }

    public List<CardDeck> findAll() {
        return em.createQuery(
                "SELECT c FROM CardDeck c ORDER BY c.id",
                CardDeck.class
        ).getResultList();
    }

    public CardDeck update(CardDeck cardDeck) {
        return em.merge(cardDeck);
    }

    public void remove(Long id) {
        CardDeck cardDeck = findById(id);

        if (cardDeck != null) {
            em.remove(cardDeck);
        }
    }
}
