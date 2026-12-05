package websocket.messages;

public class ServerNotificationMessage extends ServerMessage{

    private String message;

    public ServerNotificationMessage(ServerMessageType type, String message){
        super(type);
        this.message = message;
    }

    public String getErrorMessage() {
        return message;
    }
}
