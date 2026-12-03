package Networking;

import client.exceptions.ResponseException;
import model.AuthData;
import model.GameList;
import model.LoginAttempt;
import model.UserData;

public class WebSocketServerFacade implements Communicator{
    private final HttpServerFacade httpFacade;

    public WebSocketServerFacade(String serverUrl){
        this.httpFacade = new HttpServerFacade(serverUrl);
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
}
