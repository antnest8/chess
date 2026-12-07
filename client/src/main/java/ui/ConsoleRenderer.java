package ui;

import client.StateSupplier;
import websocket.messages.ServerMessage;

public class ConsoleRenderer {
    private String lastNotification;
    private String username;
    private StateSupplier supplier;

    public ConsoleRenderer(StateSupplier supplier){
        this.supplier = supplier;
    }

    public void welcomeMessage(){
        System.out.print("""
                ---------------------------------------------
                |♔♕♗♘♖♙ Welcome to ChessClient ♟♜♞♝♛♚|
                ---------------------------------------------
                
                            (type 'help' if needed)
                """);
    }

    public void notGameInput(){
        System.out.print(EscapeSequences.ERASE_SCREEN);
        inputMessage();
    }


    public void unrecognizedInputMessage(){
        System.out.print(EscapeSequences.ERASE_SCREEN);
        System.out.print(EscapeSequences.SET_TEXT_COLOR_RED + "Unrecognized input. Type 'help' to see options."
                + EscapeSequences.RESET_TEXT_COLOR
                + "\n\n");
        inputMessage();
    }

    public void setUsername(String username){
        this.username = username;
    }

    private void inputMessage(){
        System.out.print("Last Notification:" + EscapeSequences.SET_TEXT_COLOR_BLUE + lastNotification
                + EscapeSequences.RESET_TEXT_COLOR
                + "\n\n");
        String name = username != null ? username : "no user";
        System.out.print("ChessClient" +  EscapeSequences.WHITE_PAWN +"(User: " + EscapeSequences.SET_TEXT_ITALIC + name + EscapeSequences.RESET_TEXT_ITALIC
                + ") >>"
        );
    }
}
