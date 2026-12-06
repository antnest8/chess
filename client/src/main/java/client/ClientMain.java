package client;


import Networking.Communicator;
import Networking.FullCommunicator;
import Networking.HttpServerFacade;

public class ClientMain {
    public static void main(String[] args) {
        FullCommunicator facade = new FullCommunicator("http://localhost:" + 8080);
        GameClient client = new GameClient(facade);
        client.run();
        System.out.println("Exited. Bye!");
        System.exit(0);
    }
}
