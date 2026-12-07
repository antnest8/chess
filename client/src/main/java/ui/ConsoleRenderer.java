package ui;

import chess.ChessMove;
import client.GameClient;
import client.StateSupplier;
import model.GameData;

import java.util.Collection;


public class ConsoleRenderer {
    private String lastNotification;
    private final StateSupplier supplier;

    public ConsoleRenderer(StateSupplier supplier){
        this.supplier = supplier;
    }


    private void inputMessage(){

        if(supplier.getState() == GameClient.GameState.IN_GAME) {
            String message = lastNotification != null ? lastNotification : "No messages have been received";

            System.out.print("Last Notification: " + EscapeSequences.SET_TEXT_COLOR_BLUE + message
                    + EscapeSequences.RESET_TEXT_COLOR);
        }
        String username = supplier.getUsername();
        String name = username != null ? username : "no user";
        System.out.print("\n\nChessClient" +  EscapeSequences.WHITE_PAWN +"(User: "
                + EscapeSequences.SET_TEXT_ITALIC + name + EscapeSequences.RESET_TEXT_ITALIC
                + ") >>"
        );
    }

    private void displayBoard(GameData game){
        System.out.println("\n\n" + BoardRenderer.render(game, supplier.getUsername()));
    }

    /*
     *                                -------------------------
     *    /-/-/-/-/-/-/-/-/-/-/-/-/-  | Auth/NoAuth functions |  -\-\-\-\-\-\-\-\-\-\-\-\-\-\
     *                                -------------------------
     */

    public void welcomeMessage(){
        System.out.print("""
                ---------------------------------------------
                |♔♕♗♘♖♙ Welcome to ChessClient ♟♜♞♝♛♚|
                ---------------------------------------------
                
                        \u001B[38;5;242m (type 'help' if needed) \u001B[39m
                            
                """);

        inputMessage();
    }


    public void errorMessage(String msg){
        System.out.print(EscapeSequences.ERASE_SCREEN);

        if(supplier.getState() == GameClient.GameState.IN_GAME){
            displayBoard(supplier.getGame());
        }

        System.out.print(EscapeSequences.SET_TEXT_COLOR_RED + msg
                + EscapeSequences.RESET_TEXT_COLOR
                + "\n\n");
        inputMessage();
    }

    public void successMessage(String msg){
        System.out.print(EscapeSequences.ERASE_SCREEN);

        if(supplier.getState() == GameClient.GameState.IN_GAME){
            displayBoard(supplier.getGame());
        }

        System.out.print(EscapeSequences.SET_TEXT_COLOR_GREEN + msg
                + EscapeSequences.RESET_TEXT_COLOR
                + "\n\n");
        inputMessage();
    }

    /*
     *                                ----------------------
     *    /-/-/-/-/-/-/-/-/-/-/-/-/-  | gameplay functions |  -\-\-\-\-\-\-\-\-\-\-\-\-\-\
     *                                ----------------------
     */

    public void showhint(Collection<ChessMove> moves){
        System.out.print(EscapeSequences.ERASE_SCREEN);

        if(supplier.getState() == GameClient.GameState.IN_GAME){
            System.out.println("\n\n" + BoardRenderer.renderHint(supplier.getGame(), supplier.getUsername(), moves));
        }

        inputMessage();
    }

    public void resignConfirmation(){
        System.out.print(EscapeSequences.ERASE_SCREEN);
        System.out.print("""
                ---------------------------------------------
                | Are you sure you want to resign this game?|
                |      type (yes/no) or (Y/N)               |
                ---------------------------------------------
                
                >>>""");
    }


    /*
     *                                ----------------------
     *    /-/-/-/-/-/-/-/-/-/-/-/-/-  |   Help functions   |  -\-\-\-\-\-\-\-\-\-\-\-\-\-\
     *                                ----------------------
     */

    public void unauthOptions(){
        System.out.print(EscapeSequences.ERASE_SCREEN);

        System.out.println("ChessClient Options - currently not logged in.\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - exit:"
                + EscapeSequences.RESET_TEXT_COLOR + " exits the program\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - register <username> <password> <email>: "
                + EscapeSequences.RESET_TEXT_COLOR + "registers a new user\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - login <username> <password>: "
                + EscapeSequences.RESET_TEXT_COLOR + "logs into a previously registered account\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - help: "
                + EscapeSequences.RESET_TEXT_COLOR + "displays this text\n"
        );
        inputMessage();
    }


    public void authedOptions(){
        System.out.print(EscapeSequences.ERASE_SCREEN);

        System.out.print("ChessClient Options - logged in as "+ supplier.getUsername() +".\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - exit: "
                + EscapeSequences.RESET_TEXT_COLOR + "exits the program\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - logout: " +
                EscapeSequences.RESET_TEXT_COLOR + "log out\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - create <game_name>: " +
                EscapeSequences.RESET_TEXT_COLOR + "create a game\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - list : " +
                EscapeSequences.RESET_TEXT_COLOR + "list all the games\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - play <game_id> <WHITE/BLACK>: "
                + EscapeSequences.RESET_TEXT_COLOR + "join a game to play\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - observe <game_id>: "
                + EscapeSequences.RESET_TEXT_COLOR + "displays board of a game\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + " - help: "
                + EscapeSequences.RESET_TEXT_COLOR + "displays this text\n\n");

        inputMessage();
    }

    public void gameOptions(){
        System.out.print(EscapeSequences.ERASE_SCREEN);

        System.out.print("ChessClient Options - logged in as "+ supplier.getUsername() +".\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + "move <starting position> <end position>: "
                + EscapeSequences.RESET_TEXT_COLOR + "executes a move and changes turn\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + "hint <starting position>: "
                + EscapeSequences.RESET_TEXT_COLOR + "displays valid moves for a position\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + "reload: "
                + EscapeSequences.RESET_TEXT_COLOR + "refreshes the chess board (good for troubleshooting).\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + "leave: "
                + EscapeSequences.RESET_TEXT_COLOR + "exits the game and opens a spot\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + "resign: "
                + EscapeSequences.RESET_TEXT_COLOR + "ends game, giving the victory to your opponent\n"
                + EscapeSequences.SET_TEXT_COLOR_GREEN + "help: "
                + EscapeSequences.RESET_TEXT_COLOR + "displays this text\n\n");
        inputMessage();
    }

    /*
     *                                ----------------------
     *    /-/-/-/-/-/-/-/-/-/-/-/-/-  |  Websocket methods |  -\-\-\-\-\-\-\-\-\-\-\-\-\-\
     *                                ----------------------
     */

    public void websocketError(String msg){
        System.out.print(EscapeSequences.ERASE_SCREEN);
        //this is hacky and I like it
        lastNotification = EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.SET_TEXT_COLOR_RED + msg;

        if(supplier.getState() == GameClient.GameState.IN_GAME){
            displayBoard(supplier.getGame());
        }

        inputMessage();
    }

    public void websocketLoad(GameData game){
        System.out.print(EscapeSequences.ERASE_SCREEN);
        displayBoard(game);
        inputMessage();
    }

    public void websocketNotify(String msg){
        System.out.print(EscapeSequences.ERASE_SCREEN);
        lastNotification = msg;

        if(supplier.getState() == GameClient.GameState.IN_GAME){
            displayBoard(supplier.getGame());
        }

        inputMessage();
    }



}
