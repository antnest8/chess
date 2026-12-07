package client;

import Networking.FullCommunicator;
import Networking.Observer;
import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import client.exceptions.*;
import model.*;
import ui.BoardRenderer;
import ui.ConsoleRenderer;
import ui.EscapeSequences;
import websocket.messages.ServerErrorMessage;
import websocket.messages.ServerLoadMessage;
import websocket.messages.ServerMessage;
import websocket.messages.ServerNotificationMessage;

import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.logging.Logger;

public class GameClient implements Observer, StateSupplier{
    //state
    public enum GameState {
        EXIT,
        UNAUTHORIZED,
        AUTHORIZED,
        IN_GAME,
        RESIGN,
    };
    private GameState state;
    private AuthData auth = null;
    private GameData gameInfo = null;
    private String lastNotification;
    private ConsoleRenderer display;

    private Logger logger = Logger.getLogger(GameClient.class.getName());

    //attributes
    private final FullCommunicator facade;


    public GameClient(FullCommunicator facade){
        this.facade = facade;
        facade.registerObserver(this);
        display = new ConsoleRenderer(this);
    }

    public GameState getState(){
        return state;
    }

    public String getUsername(){
        if(auth == null){
            return null;
        }else{
            return auth.username();
        }
    }


    /*
     *                                     -------------------
     *    /-/-/-/-/-/-/-/-/-/-/-/-/-/-/-/  |     REPL/IO     |  -\-\-\-\-\-\-\-\-\-\-\-\-\-\-\-\
     *                                     -------------------
     */


    public void run() {
        state = GameState.UNAUTHORIZED;
        try (Scanner consoleIn = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while(!state.equals(GameState.EXIT)){
                display.notGameInput();
                String line = consoleIn.nextLine();

                if(!line.isBlank()) {
                    switch(state){
                        case GameState.UNAUTHORIZED -> handleUnauthorized(line);
                        case GameState.AUTHORIZED -> handleAuthorized(line);
                        case GameState.IN_GAME -> handleGame(line);
                        case GameState.RESIGN -> confirmResign(line);
                        default -> logger.warning("WARNING! Unintended State Achieved: " + state);
                    };
                }
            }
        } catch (Exception e) {
            System.err.println("Critical error: " + e.getMessage());
        }
    }




    private void handleUnauthorized(String in){
        String[] lineOps = in.split(" ");

        switch(lineOps[0]){
            case "exit" -> handleExit();
            case "help" -> unauthOptions();
            case "login" -> handleLogin(lineOps);
            case "register" -> handleRegister(lineOps);
            default -> display.unrecognizedInputMessage();
        };
    }

    private void handleAuthorized(String in){
        String[] lineOps = in.split(" ");

        switch(lineOps[0]){
            case "exit" -> handleExit();
            case "help" -> authedOptions();
            case "logout" -> handleLogout();
            case "create" -> handleCreateGame(lineOps);
            case "list" -> handleListGame();
            case "play" -> handleJoinGame(lineOps);
            case "observe" -> handleObserveGame(lineOps);
            default -> display.unrecognizedInputMessage();
        };
    }

    private void handleGame(String in){
        String[] lineOps = in.split(" ");

        switch(lineOps[0]){
            case "reload" -> handleReload();
            case "help" -> gameOptions();
            case "leave" -> handleLeave();
            case "move" -> handleMove(lineOps);
            case "resign" -> handleResign();
            case "hint" -> handleHint(lineOps);
            case "forceexit" -> handleExit(); //for debug mostly...
            default -> display.unrecognizedInputMessage();
        };
    }


    public void notify(ServerMessage message){
        if(!state.equals(GameState.IN_GAME) && !state.equals(GameState.RESIGN)){
            System.out.println("WARNING! Recieving Websocket messages outside of game");
        }else{
            switch(message.getServerMessageType()){
                case ServerMessage.ServerMessageType.LOAD_GAME -> {
                    ServerLoadMessage msg = (ServerLoadMessage) message;
                    System.out.println(BoardRenderer.render(msg.getGame(), auth.username()));
                }
                case ServerMessage.ServerMessageType.NOTIFICATION -> {
                    ServerNotificationMessage msg = (ServerNotificationMessage) message;
                    System.out.println(msg.getMessage());
                }
                case ServerMessage.ServerMessageType.ERROR -> {
                    ServerErrorMessage msg = (ServerErrorMessage) message;
                    System.out.println(msg.getErrorMessage());
                }
                default -> System.out.println("Recieved a " + message.getServerMessageType() + " from the server");
            }
        }
    }


    /*
     *                                ---------------------------
     *    /-/-/-/-/-/-/-/-/-/-/-/-/-  | Client Logic: pre-login |  -\-\-\-\-\-\-\-\-\-\-\-\-\-\
     *                                ---------------------------
     */

    private String unauthOptions(){
        return "ChessClient Options - currently not logged in.\n"
                + "exit: exits the program\n"
                + "register <username> <password> <email>: registers a new user\n"
                + "login <username> <password>: logs into a previously registered account\n"
                + "help: displays this text";
    }

    private String handleExit(){
        String result = "";
        if(!state.equals(GameState.UNAUTHORIZED)){ //this should be good enough
            result += handleLogout() + "\n";
        }
        state = GameState.EXIT;
        return result + "Exiting ChessClient...";
    }


    private void forceExit(){
        state = GameState.EXIT;
    }

    private String handleRegister(String[] lineOps){
        try{
            if(lineOps.length < 4) {
                return "Malformed request: Use 'register <username> <password> <email>'";
            }

            auth = facade.register(new UserData(lineOps[1], lineOps[2], lineOps[3]));
            state = GameState.AUTHORIZED;
            return "Succesfully logged in. Try 'help' for new options.";
        } catch(NameTakenError e){
            return "Username already taken. Try again";
        } catch(ServerError e){
            return "Unknown Server Error: Try again or check connection";
        } catch(ResponseException e){
            forceExit();
            return "Fatal Client Error: exiting...";
        }
    }

    private String handleLogin(String[] lineOps){
        try{
            if(lineOps.length < 3) {
                return "Malformed request: Use 'login <username> <password>'";
            }

            auth = facade.login(new LoginAttempt(lineOps[1], lineOps[2]));
            state = GameState.AUTHORIZED;
            return "Succesfully logged in. Try 'help' for new options.";
        } catch(UnauthorizedError e){
            return "Login information incorrect. Try again";
        } catch(ServerError e){
            return "Unknown Server Error: Try again or check connection";
        } catch(ResponseException e){
            forceExit();
            return "Fatal Client Error: exiting...";
        }
    }


    /*
     *                                ----------------------------
     *    /-/-/-/-/-/-/-/-/-/-/-/-/-  | Client Logic: authorized |  -\-\-\-\-\-\-\-\-\-\-\-\-\-\
     *                                ----------------------------
     */

    private String authedOptions(){
        return "ChessClient Options - logged in as "+ auth.username() +".\n"
                + "exit: exits the program\n"
                + "logout: log out\n"
                + "create <game_name>: create a game\n"
                + "list : list all the games\n"
                + "play <game_id> <WHITE/BLACK>: join a game to play\n"
                + "observe <game_id>: displays board of a game\n"
                + "help: displays this text";
    }

    private String handleLogout(){
        try{
            facade.logout(auth);
            auth = null;
            state = GameState.UNAUTHORIZED;
        } catch(ServerError e){
            return "Server Unresponsive: Logout failed.";
        } catch(ResponseException e){
            forceExit();
            return "Fatal Client Error: Client exiting...";
        }

        return "Logged out succesfully!";
    }



    private String handleCreateGame(String[] lineOps){
        try{
            if(lineOps.length < 2) {
                return "Malformed request: Use 'create <game_name>'";
            }
            facade.createGame(auth, lineOps[1]);
            return "Game created! Use 'list' to see open games";
        } catch(UnauthorizedError e){
            state = GameState.UNAUTHORIZED;
            auth = null;
            return "Unauthorized! Re-login please";
        } catch(ServerError e){
            return "Unknown Server Error: Try again or check connection";
        } catch(ResponseException e){
            forceExit();
            return "Fatal Client Error: exiting...";
        }
    }

    private String handleListGame(){
        try{
            StringBuilder result = new StringBuilder();
            GameList list = facade.listGames(auth);
            for(GameData game : list.games()){
                result.append(game.gameID()).append(". ");
                result.append("Name: ").append(game.gameName());
                result.append(" White: ").append(game.whiteUsername()).append(" Black: ").append(game.blackUsername());
                result.append("\n");
            }
            return "Games:\n" + result;
        } catch(UnauthorizedError e){
            state = GameState.UNAUTHORIZED;
            auth = null;
            return "Unauthorized! Re-login please";
        } catch(ServerError e){
            return "Unknown Server Error: Try again or check connection";
        } catch(ResponseException e){
            forceExit();
            return "Fatal Client Error: exiting...";
        }
    }

    private String handleJoinGame(String[] lineOps){
        try{
            if(lineOps.length < 3) {
                return "Malformed request: Use 'play <game_id> <WHITE/BLACK>'";
            }

            if(!"WHITE".equalsIgnoreCase(lineOps[2]) && !"BLACK".equalsIgnoreCase(lineOps[2])){
                return "Unable to parse " + lineOps[2] + " as WHITE or BLACK. Please try again.";
            }

            facade.joinGame(auth, Integer.parseInt(lineOps[1]), lineOps[2].toUpperCase());
            facade.connect(auth.authToken(), Integer.parseInt(lineOps[1]));
            state = GameState.IN_GAME;
            gameInfo = facade.getGame(auth.authToken(), Integer.parseInt(lineOps[1]));

            return "Game joined! (note: use 'observe' to see board for now)";
        } catch(UnauthorizedError e){
            state = GameState.UNAUTHORIZED;
            auth = null;
            return "Unauthorized! Re-login please";

        } catch(GameNotFoundError e){
            return "Game not found! Please use the correct ID (i.e 'list')";

        } catch(NameTakenError e){
            return "Player color already taken. Please check available spaces with 'list'.";
        }catch(ServerError e){
            return "Unknown Server Error: Try again or check connection";
        } catch(ResponseException e){
            forceExit();
            return "Fatal Client Error: exiting...";
        }
    }

    private String handleObserveGame(String[] lineOps){
        try{
            if(lineOps.length < 2) {
                return "Malformed request: Use 'play <game_id>'";
            }

            gameInfo = facade.getGame(auth.authToken(), Integer.parseInt(lineOps[1]));
            facade.connect(auth.authToken(), Integer.parseInt(lineOps[1]));
            state = GameState.IN_GAME;

            if(gameInfo == null) {
                return "Game not found! Try again (i.e 'list')";
            }



            return BoardRenderer.render(gameInfo, auth.username());
        } catch(UnauthorizedError e){
            state = GameState.UNAUTHORIZED;
            auth = null;
            return "Unauthorized! Re-login please";
        } catch(GameNotFoundError e){
            return "Game not found! Please use the correct ID (i.e 'list')";
        }catch(ServerError e){
            return "Unknown Server Error: Try again or check connection";
        } catch(ResponseException e){
            forceExit();
            return "Fatal Client Error: exiting...";
        }
    }


    /*
     *                                ----------------------
     *    /-/-/-/-/-/-/-/-/-/-/-/-/-  | Client Logic: game |  -\-\-\-\-\-\-\-\-\-\-\-\-\-\
     *                                ----------------------
     */


    private String gameOptions(){
        return "ChessClient Options - logged in as "+ auth.username() +".\n"
                + "move <starting position> <end position>: executes a move and changes turn\n"
                + "hint <starting position>: displays valid moves for a position\n"
                + "reload: refreshes the chess board (good for troubleshooting).\n"
                + "leave: exits the game and opens a spot\n"
                + "resign: ends game, giving the victory to your opponent\n"
                + "help: displays this text";
    }

    private String handleMove(String[] params){
        if(params.length < 3){
            return "You must specify a pieces start position and end position\n"
                    + "i.e move A1 C5";
        } else if(params[1].length() != 2 || params[2].length() != 2){
            return "Chess positions should be rendered as <column letter><row number> such as A1";
        }

        try{
            ChessMove proposedMove = ChessMove.fromString(params[1] + "->" + params[2] + "\nPromotion:");
            ChessGame game = gameInfo.game().rehydrate();

            if(game.couldPromote(proposedMove)){
                facade.makeMove(auth.authToken(), gameInfo.gameID(),
                        new ChessMove(proposedMove.getStartPosition(), proposedMove.getEndPosition(),
                                ChessPiece.PieceType.QUEEN));
            } else{
                facade.makeMove(auth.authToken(), gameInfo.gameID(), proposedMove);
            }
            return "Move Sent";

        } catch (ResponseException e) {
            return "Move could not send to server... try again?";
        }
    }



    private String handleHint(String[] params){
        if(params.length < 2){
            return "You must specify a piece's position to get move hints\n"
                    + "i.e hint A1";
        } else if(params[1].length() != 2){
            return "Chess positions should be rendered as <column letter><row number> such as A1";
        }

        try{
            ChessGame game = gameInfo.game().rehydrate();
            return BoardRenderer.renderHint(gameInfo, auth.username(), game.validMoves(ChessPosition.fromString(params[1])));
        }catch(ArrayIndexOutOfBoundsException ex){
            return ex.getMessage();
        }
    }

    private String handleReload(){
        try{
            gameInfo = facade.getGame(auth.authToken(), gameInfo.gameID());
            return BoardRenderer.render(gameInfo, auth.username());
        } catch (ResponseException e) {
            return "Game reload failed. Server unresponsive... try again?";
        }
    }

    private String handleLeave(){
        try{
            facade.leave(auth.authToken(), gameInfo.gameID());
            state = GameState.AUTHORIZED;
            return "Game left";
        } catch (ResponseException e) {
            return "Leaving game failed. Server unresponsive... try again?";
        }
    }

    private String handleResign(){
        state = GameState.RESIGN;
        return "Are you sure you want to resign? (yes/no):";
    }

    private String confirmResign(String line){
        if(line.equalsIgnoreCase("yes") || line.equalsIgnoreCase("y")){
            try {
                state = GameState.AUTHORIZED;
                facade.resign(auth.authToken(), gameInfo.gameID());
                return "Resigned game";
            } catch(ResponseException ex){
                return "Failed to resign game: try again";
            }
        }else{
            state = GameState.IN_GAME;
            return "Returning to game.";
        }
    }


}
