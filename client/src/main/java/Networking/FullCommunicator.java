package Networking;

import chess.ChessMove;
import client.exceptions.ResponseException;
import model.AuthData;
import model.GameList;
import model.LoginAttempt;
import model.UserData;

import java.util.ArrayList;

public class FullCommunicator implements Communicator{
    private final HttpServerFacade httpFacade;
    private final WebSocketFacade wsFacade;

    public FullCommunicator(String serverUrl){
        this.httpFacade = new HttpServerFacade(serverUrl);
        this.wsFacade = new WebSocketFacade(serverUrl);
    }

    public void clear() throws ResponseException{
        httpFacade.clear();
    }

    public AuthData register(UserData user) throws ResponseException{
        return httpFacade.register(user);
    }

    public AuthData login(LoginAttempt login) throws ResponseException{
        return httpFacade.login(login);
    }

    public void logout(AuthData auth) throws ResponseException{
        httpFacade.logout(auth);
    }

    public GameList listGames(AuthData auth) throws ResponseException{
        return httpFacade.listGames(auth);
    }

    public void createGame(AuthData auth, String gameName) throws ResponseException{
        httpFacade.createGame(auth, gameName);
    }

    public void joinGame(AuthData auth, int gameID, String color) throws ResponseException{
        httpFacade.joinGame(auth, gameID, color);
    }

    public void getGame(String authToken, int gameID) throws ResponseException{
        httpFacade.getGame(authToken, gameID);
    }

    public void registerObserver(Observer obs){
        this.wsFacade.registerObserver(obs);
    }

    public void connect(String authToken, int gameID) throws ResponseException{
        wsFacade.connect(authToken, gameID);
    }

    public void leave(String authToken, int gameID) throws ResponseException{
        wsFacade.leave(authToken, gameID);
    }

    public void resign(String authToken, int gameID) throws ResponseException{
        wsFacade.resign(authToken, gameID);
    }

    public void makeMove(String authToken, int gameID, ChessMove move) throws ResponseException{
        wsFacade.makeMove(authToken, gameID, move);
    }



}
