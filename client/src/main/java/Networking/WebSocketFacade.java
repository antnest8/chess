package Networking;

import chess.ChessMove;
import client.exceptions.ResponseException;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.commands.UserMoveCommand;
import websocket.messages.ServerErrorMessage;
import websocket.messages.ServerLoadMessage;
import websocket.messages.ServerMessage;
import websocket.messages.ServerNotificationMessage;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;

import static com.google.gson.internal.bind.TypeAdapters.URI;

public class WebSocketFacade extends Endpoint {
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
                ServerMessage msg = unserializeMessage(message);
                notifyAll(msg);
            });
        } catch (DeploymentException | IOException | URISyntaxException ex) {
            throw new RuntimeException(ex.getMessage());
        }
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig){
    }

    public void connect(String authToken, int gameID) throws ResponseException {
        try{
            UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID);
            session.getBasicRemote().sendText(new Gson().toJson(command));
        } catch(IOException ex){
            throw new ResponseException("Websocket Message failed to send: connection()");
        }
    }

    public void leave(String authToken, int gameID) throws ResponseException{
        try{
            UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID);
            session.getBasicRemote().sendText(new Gson().toJson(command));
        } catch(IOException ex){
            throw new ResponseException("Websocket Message failed to send: leave()");
        }
    }

    public void resign(String authToken, int gameID) throws ResponseException{
        try{
            UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID);
            session.getBasicRemote().sendText(new Gson().toJson(command));
        } catch(IOException ex){
            throw new ResponseException("Websocket Message failed to send: resign()");
        }
    }

    public void makeMove(String authToken, int gameID, ChessMove move)throws ResponseException{
        try{
            UserMoveCommand moveCommand = new UserMoveCommand(authToken, gameID, move);
            session.getBasicRemote().sendText(new Gson().toJson(moveCommand));

        } catch(IOException ex){
            throw new ResponseException("Websocket Message failed to send: makeMove()");
        }
    }

    private void notifyAll(ServerMessage msg) {
        for (Observer obs : registeredObservers){
            obs.notify(msg);
        }
    }

    public void registerObserver(Observer obs){
        registeredObservers.add(obs);
    }

    private ServerMessage unserializeMessage(String jsonMsg){
        JsonObject jsonObject = new Gson().fromJson(jsonMsg, JsonObject.class);

        return switch(ServerMessage.ServerMessageType.valueOf(jsonObject.get("serverMessageType").getAsString())){
            case ServerMessage.ServerMessageType.ERROR -> new Gson().fromJson(jsonObject, ServerErrorMessage.class);
            case ServerMessage.ServerMessageType.LOAD_GAME -> new Gson().fromJson(jsonObject, ServerLoadMessage.class);
            case ServerMessage.ServerMessageType.NOTIFICATION ->
                    new Gson().fromJson(jsonObject, ServerNotificationMessage.class);
            default -> new Gson().fromJson(jsonObject, ServerMessage.class);
        };
    }

}
