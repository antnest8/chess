package Networking;

import client.exceptions.ResponseException;
import model.AuthData;
import model.GameList;
import model.LoginAttempt;
import model.UserData;

import java.util.Map;

public interface Communicator {
    public void clear() throws ResponseException;

    public AuthData register(UserData user) throws ResponseException;

    public AuthData login(LoginAttempt login) throws ResponseException;

    public void logout(AuthData auth) throws ResponseException;

    public GameList listGames(AuthData auth) throws ResponseException;

    public void createGame(AuthData auth, String gameName) throws ResponseException;

    public void joinGame(AuthData auth, int gameID, String color) throws ResponseException;

    public void registerObserver(Observer obs);
}
