package server.websocket;

import com.google.gson.Gson;
import dataaccess.exceptions.DataAccessException;
import io.javalin.websocket.*;
import model.GameData;

import service.ChessService;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerLoadMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private final ChessService service;
    private final ConnectionManager connections = new ConnectionManager();

    public WebSocketHandler(ChessService service){
        this.service = service;
    }

    public void handleConnect(WsConnectContext ctx){
        System.out.println("Note: Websocket Connected");
        ctx.enableAutomaticPings();
    }

    public void handleMessage(WsMessageContext ctx){
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        SessionConnection connection = new SessionConnection(ctx.session);

        parseCommand(command, connection);
    }

    public void handleClose(WsCloseContext ctx){
        System.out.println("Note: Websocket disconnected");
        connections.removeAll(new SessionConnection(ctx.session));
    }


    private void parseCommand(UserGameCommand command, Connection connection){
        if(!service.tokenValid(command.getAuthToken())){
            try {
                String msg = new Gson().toJson(new ServerMessage(ServerMessage.ServerMessageType.ERROR, "Unauthorized"));
                connection.send(msg);
            }catch (IOException ex){
                connections.removeAll(connection);
            }
        }else {

            switch (command.getCommandType()) {
                case CONNECT -> connect(connection, command);
                case LEAVE -> leave(connection, command);
                case RESIGN -> resign(connection, command);
                case MAKE_MOVE -> makeMove(connection, command);
            }
        }
    }

    private void connect(Connection connection, UserGameCommand command){
        try {
            try {
                GameData game = service.getGame(command.getGameID());

                //return a LOAD_GAME message to sender
                String msg = new Gson().toJson(new ServerLoadMessage(game));
                connection.send(msg);

                connections.add(connection, command.getGameID());

                //send notification to others
                String userType;
                if(game.whiteUsername().equalsIgnoreCase(command.getUsername()) ||
                        game.blackUsername().equalsIgnoreCase(command.getUsername())){
                    userType = "a player.";
                } else{
                    userType = "an observer.";
                }
                connections.broadcastAll(command.getGameID(), new ServerMessage(
                        ServerMessage.ServerMessageType.NOTIFICATION,
                        command.getUsername() + "joined the game as " + userType
                ));
            } catch (DataAccessException ex) {
                String msg = new Gson().toJson(new ServerMessage(
                        ServerMessage.ServerMessageType.ERROR, "Game Not Found"));
                connection.send(msg);
            }
        }catch(IOException ex){
            connections.removeAll(connection);
        }
    }

    private void leave(Connection connection, UserGameCommand command){

        connections.remove(connection, command.getGameID());
        connections.broadcastAll(command.getGameID(), new ServerMessage(
                ServerMessage.ServerMessageType.NOTIFICATION,
                command.getUsername() + "has left the game"
        ));
    }

    private void resign(Connection connection, UserGameCommand command){

    }

    private void makeMove(Connection connection, UserGameCommand command){

    }
}
