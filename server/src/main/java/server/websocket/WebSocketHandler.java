package server.websocket;

import com.google.gson.Gson;
import dataaccess.exceptions.DataAccessException;
import io.javalin.websocket.*;
import org.eclipse.jetty.server.Authentication;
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
        switch(command.getCommandType()){
            case CONNECT -> connect(connection, command);
            case LEAVE -> leave(connection, command);
            case RESIGN -> resign(connection, command);
            case MAKE_MOVE -> makeMove(connection, command);
        }
    }

    private void connect(Connection connection, UserGameCommand command){
        try {
            try {
                String msg = new Gson().toJson(new ServerLoadMessage(service.getGame(command.getGameID())));
                connection.send(msg);
                connections.add(connection, command.getGameID());
                connections.broadcastAll(command.getGameID(), new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION));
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

    }

    private void resign(Connection connection, UserGameCommand command){

    }

    private void makeMove(Connection connection, UserGameCommand command){

    }
}
