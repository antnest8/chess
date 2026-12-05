package websocket.messages;

public class ServerErrorMessage extends ServerMessage{

    private String errorMessage;

    public ServerErrorMessage(ServerMessageType type, String errorMessage){
        super(type);
        this.errorMessage = errorMessage;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
