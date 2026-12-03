package server.websocket;

import io.javalin.websocket.*;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    public void handleConnect(WsConnectContext ctx){
        System.out.println("Note: Websocket Connected");
        ctx.enableAutomaticPings();
    }

    public void handleMessage(WsMessageContext ctx){

    }

    public void handleClose(WsCloseContext ctx){

    }
}
