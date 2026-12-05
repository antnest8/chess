package websocket.messages;

import model.GameData;

public class ServerLoadMessage extends ServerMessage{
    private final GameData gameInfo;

    public ServerLoadMessage(GameData gameInfo){
        super(ServerMessageType.LOAD_GAME);
        this.gameInfo = gameInfo;
    }

    public GameData getGameData(){
        return gameInfo;
    }
}
