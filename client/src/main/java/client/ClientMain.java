package client;


import Networking.Communicator;
import Networking.ServerFacade;

public class ClientMain {
    public static void main(String[] args) {
        Communicator facade = new ServerFacade("http://localhost:" + 8080);
        new GameClient(facade);
        System.out.println("Exited. Bye!");
        System.exit(0);
    }
}
