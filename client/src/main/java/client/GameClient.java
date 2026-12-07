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
            display.welcomeMessage();

            while(!state.equals(GameState.EXIT)){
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
            case "help" -> display.unauthOptions();
            case "login" -> handleLogin(lineOps);
            case "register" -> handleRegister(lineOps);
            default -> display.errorMessage("Unrecognized input. Type 'help' to see options.");
        };
    }

    private void handleAuthorized(String in){
        String[] lineOps = in.split(" ");

        switch(lineOps[0]){
            case "exit" -> handleExit();
            case "help" -> display.authedOptions();
            case "logout" -> handleLogout();
            case "create" -> handleCreateGame(lineOps);
            case "list" -> handleListGame();
            case "play" -> handleJoinGame(lineOps);
            case "observe" -> handleObserveGame(lineOps);
            default -> display.errorMessage("Unrecognized input. Type 'help' to see options.");
        };
    }

    private void handleGame(String in){
        String[] lineOps = in.split(" ");

        switch(lineOps[0]){
            case "reload" -> handleReload();
            case "help" -> display.gameOptions();
            case "leave" -> handleLeave();
            case "move" -> handleMove(lineOps);
            case "resign" -> handleResign();
            case "hint" -> handleHint(lineOps);
            case "forceexit" -> handleExit(); //for debug mostly...
            default -> display.errorMessage("Unrecognized input. Type 'help' to see options.");
        };
    }


    public void notify(ServerMessage message){
        if(!state.equals(GameState.IN_GAME) && !state.equals(GameState.RESIGN)){
            logger.warning("WARNING! Recieving Websocket messages outside of game");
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

    private void handleExit(){
        if(!state.equals(GameState.UNAUTHORIZED)){ //this should be good enough
            handleLogout();
        }
        state = GameState.EXIT;

    }


    private void forceExit(){
        state = GameState.EXIT;
    }

    private void handleRegister(String[] lineOps){
        try{
            if(lineOps.length < 4) {
                display.errorMessage("Malformed request: Use 'register <username> <password> <email>'");
            }else {

                auth = facade.register(new UserData(lineOps[1], lineOps[2], lineOps[3]));
                state = GameState.AUTHORIZED;
                display.successMessage("Succesfully logged in. Try 'help' for new options.");
            }
        } catch(NameTakenError e){
            display.errorMessage("Username already taken. Try again");
        } catch(ServerError e){
            display.errorMessage("Unknown Server Error: Try again or check connection");
        } catch(ResponseException e){
            forceExit();
            display.errorMessage("Fatal Client Error: exiting...");
        }
    }

    private void handleLogin(String[] lineOps){
        try{
            if(lineOps.length < 3) {
                display.errorMessage("Malformed request: Use 'login <username> <password>'");
            }else {

                auth = facade.login(new LoginAttempt(lineOps[1], lineOps[2]));
                state = GameState.AUTHORIZED;
                display.successMessage("Succesfully logged in. Try 'help' for new options.");
            }
        } catch(UnauthorizedError e){
            display.errorMessage("Login information incorrect. Try again");
        } catch(ServerError e){
            display.errorMessage("Unknown Server Error: Try again or check connection");
        } catch(ResponseException e){
            forceExit();
            display.errorMessage("Fatal Client Error: exiting...");
        }
    }


    /*
     *                                ----------------------------
     *    /-/-/-/-/-/-/-/-/-/-/-/-/-  | Client Logic: authorized |  -\-\-\-\-\-\-\-\-\-\-\-\-\-\
     *                                ----------------------------
     */



    private void handleLogout(){
        try{
            facade.logout(auth);
            auth = null;
            state = GameState.UNAUTHORIZED;
        } catch(ServerError e){
            display.errorMessage("Server Unresponsive: Logout failed.");
        } catch(ResponseException e){
            forceExit();
            display.errorMessage("Fatal Client Error: Client exiting...");
        }

        display.successMessage("Logged out succesfully!");
    }



    private void handleCreateGame(String[] lineOps){
        try{
            if(lineOps.length < 2) {
                display.errorMessage("Malformed request: Use 'create <game_name>'");
            }else{
            facade.createGame(auth, lineOps[1]);
            display.successMessage("Game created! Use 'list' to see open games");
            }
        } catch(UnauthorizedError e){
            state = GameState.UNAUTHORIZED;
            auth = null;
            display.errorMessage("Unauthorized! Re-login please");
        } catch(ServerError e){
            display.errorMessage("Unknown Server Error: Try again or check connection");
        } catch(ResponseException e){
            forceExit();
            display.errorMessage("Fatal Client Error: exiting...");
        }
    }

    private void handleListGame(){
        try{
            StringBuilder result = new StringBuilder();
            GameList list = facade.listGames(auth);
            //TODO:make this a display fucntion
            for(GameData game : list.games()){
                result.append(game.gameID()).append(". ");
                result.append("Name: ").append(game.gameName());
                result.append(" White: ").append(game.whiteUsername()).append(" Black: ").append(game.blackUsername());
                result.append("\n");
            }
            display.successMessage("Games:\n" + result);
        } catch(UnauthorizedError e){
            state = GameState.UNAUTHORIZED;
            auth = null;
            display.errorMessage("Unauthorized! Re-login please");
        } catch(ServerError e){
            display.errorMessage("Unknown Server Error: Try again or check connection");
        } catch(ResponseException e){
            forceExit();
            display.errorMessage("Fatal Client Error: exiting...");
        }
    }

    private void handleJoinGame(String[] lineOps){
        try{
            if(lineOps.length < 3) {
                display.errorMessage("Malformed request: Use 'play <game_id> <WHITE/BLACK>'");
            }else if(!"WHITE".equalsIgnoreCase(lineOps[2]) && !"BLACK".equalsIgnoreCase(lineOps[2])){
                display.errorMessage("Unable to parse " + lineOps[2] + " as WHITE or BLACK. Please try again.");
            }else {

                facade.joinGame(auth, Integer.parseInt(lineOps[1]), lineOps[2].toUpperCase());
                facade.connect(auth.authToken(), Integer.parseInt(lineOps[1]));
                state = GameState.IN_GAME;
                gameInfo = facade.getGame(auth.authToken(), Integer.parseInt(lineOps[1]));

                display.successMessage("Game joined! (note: use 'observe' to see board for now)");
            }
        } catch(UnauthorizedError e){
            state = GameState.UNAUTHORIZED;
            auth = null;
            display.errorMessage("Unauthorized! Re-login please");

        } catch(GameNotFoundError e){
            display.errorMessage("Game not found! Please use the correct ID (i.e 'list')");

        } catch(NameTakenError e){
            display.errorMessage("Player color already taken. Please check available spaces with 'list'.");
        }catch(ServerError e){
            display.errorMessage("Unknown Server Error: Try again or check connection");
        } catch(ResponseException e){
            forceExit();
            display.errorMessage("Fatal Client Error: exiting...");
        }
    }

    private void handleObserveGame(String[] lineOps){
        try{
            if(lineOps.length < 2) {
                display.errorMessage("Malformed request: Use 'play <game_id>'");
            }else {

                gameInfo = facade.getGame(auth.authToken(), Integer.parseInt(lineOps[1]));
                facade.connect(auth.authToken(), Integer.parseInt(lineOps[1]));
                state = GameState.IN_GAME;

                if (gameInfo == null) {
                    display.errorMessage("Game not found! Try again (i.e 'list')");
                }
            }
        } catch(UnauthorizedError e){
            state = GameState.UNAUTHORIZED;
            auth = null;
            display.errorMessage("Unauthorized! Re-login please");
        } catch(GameNotFoundError e){
            display.errorMessage("Game not found! Please use the correct ID (i.e 'list')");
        }catch(ServerError e){
            display.errorMessage("Unknown Server Error: Try again or check connection");
        } catch(ResponseException e){
            forceExit();
            display.errorMessage("Fatal Client Error: exiting...");
        }
    }


    /*
     *                                ----------------------
     *    /-/-/-/-/-/-/-/-/-/-/-/-/-  | Client Logic: game |  -\-\-\-\-\-\-\-\-\-\-\-\-\-\
     *                                ----------------------
     */




    private void handleMove(String[] params){
        if(params.length < 3){
            display.errorMessage("You must specify a pieces start position and end position\n"
                    + "i.e move A1 C5");
        } else if(params[1].length() != 2 || params[2].length() != 2){
            display.errorMessage("Chess positions should be rendered as <column letter><row number> such as A1");
        } else {

            try {
                ChessMove proposedMove = ChessMove.fromString(params[1] + "->" + params[2] + "\nPromotion:");
                ChessGame game = gameInfo.game().rehydrate();

                if (game.couldPromote(proposedMove)) {
                    facade.makeMove(auth.authToken(), gameInfo.gameID(),
                            new ChessMove(proposedMove.getStartPosition(), proposedMove.getEndPosition(),
                                    ChessPiece.PieceType.QUEEN));
                } else {
                    facade.makeMove(auth.authToken(), gameInfo.gameID(), proposedMove);
                }
                display.successMessage("Move Sent");
            } catch (ResponseException e) {
                display.errorMessage("Move could not send to server... try again?");
            }
        }
    }



    private void handleHint(String[] params){
        if(params.length < 2){
            display.errorMessage("You must specify a piece's position to get move hints\n"
                    + "i.e hint A1");
        } else if(params[1].length() != 2){
            display.errorMessage("Chess positions should be rendered as <column letter><row number> such as A1");
        }

        try{
            ChessGame game = gameInfo.game().rehydrate();
            return BoardRenderer.renderHint(gameInfo, auth.username(), game.validMoves(ChessPosition.fromString(params[1])));
        }catch(ArrayIndexOutOfBoundsException ex){
            display.errorMessage(ex.getMessage());
        }
    }

    private void handleReload(){
        try{
            gameInfo = facade.getGame(auth.authToken(), gameInfo.gameID());
            return BoardRenderer.render(gameInfo, auth.username());
        } catch (ResponseException e) {
            display.errorMessage("Game reload failed. Server unresponsive... try again?");
        }
    }

    private void handleLeave(){
        try{
            facade.leave(auth.authToken(), gameInfo.gameID());
            state = GameState.AUTHORIZED;
            display.successMessage("Succesfully left game");
        } catch (ResponseException e) {
            display.errorMessage("Leaving game failed. Server unresponsive... try again?");
        }
    }

    private String handleResign(){
        state = GameState.RESIGN;
        return "Are you sure you want to resign? (yes/no):";
    }

    private void confirmResign(String line){
        if(line.equalsIgnoreCase("yes") || line.equalsIgnoreCase("y")){
            try {
                state = GameState.AUTHORIZED;
                facade.resign(auth.authToken(), gameInfo.gameID());
                display.successMessage("Resigned game");
            } catch(ResponseException ex){
                display.errorMessage("Failed to resign game: try again");
            }
        }else{
            state = GameState.IN_GAME;
            display.successMessage("Returning to game.");
        }
    }


}
