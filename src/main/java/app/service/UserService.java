package app.service;

import app.config.HibernateConfig;
import app.dao.UserDAO;
import app.dtos.UserDTO;
import app.entities.User;
import app.exeption.ApiException;
import app.utils.PasswordUtils;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

import java.util.Locale;

public class UserService {

    private final EntityManagerFactory emf;

    public UserService(){
        this.emf = HibernateConfig.getEntityManagerFactory();
    }

    public UserService(EntityManagerFactory emf){
        this.emf = emf;
    }

    public UserDTO login(String email, String password) {

        if (email == null || email.isBlank()) {
            throw new ApiException(400, "Email påkrævet");
        }

        if (password == null || password.isBlank()) {
            throw new ApiException(400, "Password påkrævet");
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        try (EntityManager em = emf.createEntityManager()) {
            UserDAO userDAO = new UserDAO(em);

            User user = userDAO.findByEmail(email);

            if (user == null
                    || !PasswordUtils.checkPassword(
                    password,
                    user.getPassword()
            )) {
                throw new ApiException(
                        401,
                        "Forkert brugernavn eller password"
                );
            }

            return new UserDTO(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getAge()
            );
        }
    }

    public UserDTO createUser(
            String username,
            String password,
            String email
    ) {
        if (username == null || username.isBlank()) {
            throw new ApiException(400, "Brugernavn påkrævet");
        }

        if (password == null || password.isBlank()) {
            throw new ApiException(400, "Password påkrævet");
        }

        if (email == null || email.isBlank()) {
            throw new ApiException(400, "Email påkrævet");
        }

        username = username.trim();
        email = email.trim().toLowerCase(java.util.Locale.ROOT);

        String hashedPassword = PasswordUtils.hashPassword(password);
        User user = new User(username, hashedPassword, email);

        try (EntityManager em = emf.createEntityManager()) {
            UserDAO userDAO = new UserDAO(em);

            if (userDAO.existsByUsername(username)) {
                throw new ApiException(
                        409,
                        "Brugernavnet er allerede taget."
                );
            }

            if (userDAO.existsByEmail(email)) {
                throw new ApiException(
                        409,
                        "Emailadressen er allerede registreret."
                );
            }

            var transaction = em.getTransaction();

            try {
                transaction.begin();

                userDAO.create(user);

                transaction.commit();

                return new UserDTO(
                        user.getId(),
                        user.getUsername(),
                        user.getEmail(),
                        user.getAge()
                );

            } catch (Exception e) {

                if (transaction.isActive()) {
                    transaction.rollback();
                }

                throw e;
            }
        }
    }

    public UserDTO getUserById(int id) {
        try (EntityManager em = emf.createEntityManager()) {
            UserDAO userDAO = new UserDAO(em);

            User user = userDAO.findById(id);

            if (user == null) {
                throw new ApiException(
                        404,
                        "Brugeren blev ikke fundet"
                );
            }

            return new UserDTO(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getAge()
            );
        }
    }



    public UserDTO updateAge(int userId, Integer age) {

        if (age == null || age < 1 || age > 120) {
            throw new ApiException(
                    400,
                    "Alder skal være mellem 1 og 120."
            );
        }

        try (EntityManager em = emf.createEntityManager()) {

            UserDAO userDAO = new UserDAO(em);
            var transaction = em.getTransaction();

            try {
                transaction.begin();

                User user = userDAO.findById(userId);

                if (user == null) {
                    throw new ApiException(
                            404,
                            "Brugeren blev ikke fundet."
                    );
                }

                user.setAge(age);

                userDAO.update(user);

                transaction.commit();

                return new UserDTO(
                        user.getId(),
                        user.getUsername(),
                        user.getEmail(),
                        user.getAge()
                );

            } catch (Exception e) {

                if (transaction.isActive()) {
                    transaction.rollback();
                }

                throw e;
            }
        }

    }
}
