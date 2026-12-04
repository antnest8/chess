package server.websocket;

import com.google.gson.Gson;
import io.javalin.websocket.*;
import websocket.commands.UserGameCommand;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManager connections = new ConnectionManager();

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


    private void parseCommand(UserGameCommand command, SessionConnection connection){
        //TODO: Implement
    }
}
