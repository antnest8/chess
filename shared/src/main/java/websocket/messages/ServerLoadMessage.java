package websocket.messages;

import model.GameData;

public class ServerLoadMessage extends ServerMessage{
    private final GameData game;

    public ServerLoadMessage(GameData gameInfo){
        super(ServerMessageType.LOAD_GAME);
        this.game = gameInfo;
    }

    public GameData getGame(){
        return game;
    }
}
