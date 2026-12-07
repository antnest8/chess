package client;


import networking.FullCommunicator;

import java.util.logging.Level;
import java.util.logging.Logger;


public class ClientMain {
    public static void main(String[] args) {
        Logger logger = Logger.getLogger(ClientMain.class.getName());
        logger.setLevel(Level.INFO);

        try {
            FullCommunicator facade = new FullCommunicator("http://localhost:" + 8080);
            GameClient client = new GameClient(facade);
            client.run();

        }catch(Exception ex){
            logger.log(Level.SEVERE, "Client exiting due to exception", ex);
        }

        System.out.println("Exited. Bye!");
        System.exit(0);
    }
}
