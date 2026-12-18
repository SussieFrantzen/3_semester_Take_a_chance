package app.service;

import app.dao.GameBoardDAO;
import app.dao.GameNameDAO;
import app.entities.GameBoard;
import app.entities.GameName;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.Optional;

public class GameSelectionService {

    private final EntityManagerFactory emf;

    public GameSelectionService(EntityManagerFactory emf) {
        this.emf = emf;
    }

    public List<GameName> findAllWithCardDeck() {
        try (EntityManager em = emf.createEntityManager()) {
            GameNameDAO dao = new GameNameDAO(em);
            return dao.findAllWithCardDeck();
        }
    }

    public Optional<GameName> findGameNameById(Long id) {
        try (EntityManager em = emf.createEntityManager()) {
            GameNameDAO dao = new GameNameDAO(em);
            return dao.findById(id);
        }
    }

    public List<GameBoard> findBoardsByGameNameId(Long gameNameId) {
        try (EntityManager em = emf.createEntityManager()) {
            GameBoardDAO dao = new GameBoardDAO(em);
            return dao.findByGameNameId(gameNameId);
        }
    }
}