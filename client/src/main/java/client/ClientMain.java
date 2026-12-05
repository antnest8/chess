package client;


import Networking.Communicator;
import Networking.HttpServerFacade;

public class ClientMain {
    public static void main(String[] args) {
        Communicator facade = new HttpServerFacade("http://localhost:" + 8080);
        GameClient client = new GameClient(facade);
        client.run();
        System.out.println("Exited. Bye!");
        System.exit(0);
    }
}
