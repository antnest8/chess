package Networking;

import client.exceptions.ResponseException;
import client.exceptions.ServerError;
import com.google.gson.Gson;
import jakarta.websocket.ContainerProvider;
import jakarta.websocket.DeploymentException;
import jakarta.websocket.Session;
import jakarta.websocket.WebSocketContainer;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;

import static com.google.gson.internal.bind.TypeAdapters.URI;

public class WebSocketFacade {
    private final ArrayList<Observer> registeredObservers = new ArrayList<>();
    private final Session session;

    public WebSocketFacade(String url){
        try{
            url = url.replace("http", "ws");
            URI socketURI = new URI(url + "/ws");

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, socketURI);

            // Set incoming message handler
            this.session.addMessageHandler(String.class, message -> {
                ServerMessage msg = new Gson().fromJson(message, ServerMessage.class);
                notifyAll(msg);
            });
        } catch (DeploymentException | IOException | URISyntaxException ex) {
            throw new RuntimeException(ex.getMessage());
        }
    }


    public void registerObserver(Observer obs){
        registeredObservers.add(obs);
    }

}
