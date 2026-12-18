
package app;

import app.config.HibernateConfig;
import app.config.ServerConfig;
import jakarta.persistence.EntityManagerFactory;

public class Main {

    public static void main(String[] args) {

        EntityManagerFactory emf =
                HibernateConfig.getEntityManagerFactory();

        ServerConfig serverConfig =
                new ServerConfig();

        var app = serverConfig.createServer();

        app.start(7070);

        System.out.println(
                "Server startet på http://localhost:7070"
        );

        Runtime.getRuntime().addShutdownHook(
                new Thread(() -> {
                    app.stop();
                    emf.close();
                })
        );
    }
}
