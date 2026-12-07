package server.websocket;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dataaccess.exceptions.DataAccessException;
import io.javalin.websocket.*;
import model.GameData;

import service.ChessService;
import websocket.commands.UserGameCommand;
import websocket.commands.UserMoveCommand;
import websocket.messages.ServerErrorMessage;
import websocket.messages.ServerLoadMessage;
import websocket.messages.ServerMessage;
import websocket.messages.ServerNotificationMessage;

import java.io.IOException;
import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {
    private final ChessService service;
    private final ConnectionManager connections = new ConnectionManager();

    static Logger logger = Logger.getLogger(WebSocketHandler.class.getName());

    public WebSocketHandler(ChessService service){
        logger.setLevel(Level.INFO);
        logger.finest("Set Logging level to finest");



        this.service = service;
    }

    public void handleConnect(WsConnectContext ctx){
        logger.info("New Websocket Connection made");
        ctx.enableAutomaticPings();
    }

    public void handleMessage(WsMessageContext ctx){
        logger.fine("Message Recieved.");
        UserGameCommand command = unserializeCommand(ctx);
        SessionConnection connection = new SessionConnection(ctx.session);

        parseCommand(command, connection);
    }

    public void handleClose(WsCloseContext ctx){
        logger.info("Websocket connection disconnected");
        connections.removeAll(new SessionConnection(ctx.session));
    }


    private void parseCommand(UserGameCommand command, Connection connection){
        if(!service.tokenValid(command.getAuthToken())){
            sendError(connection, "Unauthorized");
        }else {

            switch (command.getCommandType()) {
                case CONNECT -> connect(connection, command);
                case LEAVE -> leave(connection, command);
                case RESIGN -> resign(connection, command);
                case MAKE_MOVE -> makeMove(connection, (UserMoveCommand) command);
            }
        }
    }

    private void connect(Connection connection, UserGameCommand command){
        logger.fine("Parsed to CONNECT message. From: " + service.getUsername(command.getAuthToken()));

        try {
            try {
                GameData game = service.getGame(command.getGameID());

                //return a LOAD_GAME message to sender
                String msg = new Gson().toJson(new ServerLoadMessage(game));
                connection.send(msg);

                connections.add(connection, command.getGameID());

                //send notification to others
                String userType;
                if(service.isPlayer(command.getAuthToken(), command.getGameID())){
                    userType = "the " + service.getPlayerColor(command.getAuthToken(), command.getGameID()) + " player.";
                } else{
                    userType = "an observer.";
                }
                logger.finer("joining userType: " + userType);

                connections.broadcastAll(command.getGameID(), connection, new ServerNotificationMessage(
                        service.getUsername(command.getAuthToken()) + " joined the game as " + userType
                ));
            } catch (DataAccessException ex) {
                sendError(connection, "Game Not Found");
            }
        }catch(IOException ex){
            connections.removeAll(connection);
        }
    }

    private void leave(Connection connection, UserGameCommand command){
        if(service.isPlayer(command.getAuthToken(), command.getGameID())){
            service.leaveGame(command.getAuthToken(), command.getGameID());
        }
        connections.remove(connection, command.getGameID());
        connections.broadcastAll(command.getGameID(), new ServerNotificationMessage(
                service.getUsername(command.getAuthToken()) + " has left the game"
        ));
    }

    private void resign(Connection connection, UserGameCommand command){
        try {
            GameData game = service.getGame(command.getGameID());

            if(!game.running()){
                sendError(connection, "Game has already finished");
            } else if(!service.isPlayer(command.getAuthToken(), command.getGameID())){
                sendError(connection, "Observer cannot resign");
            }else {

                connections.broadcastAll(command.getGameID(), new ServerNotificationMessage(
                        service.getUsername(command.getAuthToken()) + " has resigned.\n"
                ));
                connections.remove(connection, command.getGameID());

                service.finishGame(command.getGameID());

            }
        } catch (DataAccessException e) {
            sendError(connection, "Game Not Found");
        }
    }

    private void makeMove(Connection connection, UserMoveCommand command){
        if(!service.isPlayer(command.getAuthToken(), command.getGameID())){
            sendError(connection, "Observer cannot play.");
        }else if(!service.isPlayersTurn(command.getAuthToken(), command.getGameID())){
            sendError(connection, "Not your turn");
        }else{


            try {
                GameData game = service.getGame(command.getGameID());
                boolean res = service.makeMove(command.getMove(), game);
                game = service.getGame(command.getGameID());

                if(!res){
                    sendError(connection, "invalid move");
                }else{
                    connections.broadcastAll(command.getGameID(), new ServerLoadMessage(
                            game
                    )); //make sure this actually works and that I don't have to service.getGame() again
                    connections.broadcastAll(command.getGameID(), connection,
                            new ServerNotificationMessage(service.getUsername(command.getAuthToken()) + " moved " + command.getMove()));

                    checkChecking(game);
                }

            } catch (DataAccessException e) {
                sendError(connection, "Game Not Found");
            }
        }
    }

    private void checkChecking(GameData game){
        String checked = service.isChecked(game);
        if(checked != null){
            logger.info(checked + " is in check");
            //I probably need to send a message for check too
            String checkmated = service.isInCheckmate(game);
            if(checkmated != null){
                logger.info(checkmated + " is in checkmate");
                String winner = checkmated.equals("BLACK") ?
                        game.whiteUsername() : game.blackUsername();
                String loser = checkmated.equals("BLACK") ? game.blackUsername() : game.whiteUsername();
                connections.broadcastAll(game.gameID(), new ServerNotificationMessage(
                        loser + " (" + checkmated + ") is in checkmate!\n" + winner + " wins!"
                ));
                service.finishGame(game.gameID());
            }else{
                String username = checked.equals("WHITE") ? game.whiteUsername() : game.blackUsername();
                connections.broadcastAll(game.gameID(), new ServerNotificationMessage(
                        username + " (" + checked + ") is in check!"
                ));
            }
        }
    }

    private void sendError(Connection connection, String msg){
        try {
            String res = new Gson().toJson(new ServerErrorMessage(ServerMessage.ServerMessageType.ERROR, msg));
            connection.send(res);
        }catch (IOException ex){
            connections.removeAll(connection);
        }
    }

    private UserGameCommand unserializeCommand(WsMessageContext ctx){
        JsonObject jsonObject = new Gson().fromJson(ctx.message(), JsonObject.class);

        return switch(UserGameCommand.CommandType.valueOf(jsonObject.get("commandType").getAsString())){
            case UserGameCommand.CommandType.MAKE_MOVE -> new Gson().fromJson(jsonObject, UserMoveCommand.class);
            default -> new Gson().fromJson(ctx.message(), UserGameCommand.class);
        };
    }
}
