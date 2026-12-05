package server;


import java.util.logging.Logger;

public class ServerMain {
    static Logger logger = Logger.getLogger(ServerMain.class.getName());

    public static void main(String[] args) {
        var port = 8080;
        logger.fine("Starting up server on port: " + port);
        Server server = new Server();
        server.run(port);

        logger.info("♕ 240 Chess Server running on port " + port);
    }
}
