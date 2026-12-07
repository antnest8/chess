package networking;

import client.exceptions.*;
import com.google.gson.Gson;
import model.*;
import websocket.messages.ServerMessage;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

public class HttpServerFacade implements Communicator{

    private final HttpClient client = HttpClient.newHttpClient();
    private final String serverUrl;

    public HttpServerFacade(String serverUrl){
        this.serverUrl = serverUrl;
    }

    public void clear() throws ResponseException {
        handleResponse(sendRequest(buildRequest("DELETE", "/db", null, null)), null);
    }

    public AuthData register(UserData user) throws ResponseException{
        return handleResponse(sendRequest(
                buildRequest("POST", "/user", user, null)), AuthData.class);
    }

    public AuthData login(LoginAttempt login) throws ResponseException{
        return handleResponse(sendRequest(
                buildRequest("POST", "/session", login, null)), AuthData.class);
    }

    public void logout(AuthData auth) throws ResponseException{
        handleResponse(sendRequest(buildRequest("DELETE", "/session", null, auth.authToken())), null);

    }

    public GameList listGames(AuthData auth) throws ResponseException{
        return handleResponse(sendRequest(buildRequest("GET", "/game", null, auth.authToken())), GameList.class);

    }

    public void createGame(AuthData auth, String gameName) throws ResponseException{
        handleResponse(sendRequest(buildRequest("POST", "/game", Map.of("gameName", gameName), auth.authToken())), null);

    }

    public void joinGame(AuthData auth, int gameID, String color) throws ResponseException{

        handleResponse(sendRequest(
                buildRequest("PUT", "/game", Map.of("playerColor", color, "gameID", gameID), auth.authToken()))
                , null);


    }

    public GameData getGame(String authToken, int gameID) throws ResponseException{

        return handleResponse(sendRequest(buildRequest("GET", "/game?id=" + gameID, Map.of("gameID", gameID), authToken))
                , GameData.class);
    }

    private HttpRequest buildRequest(String method, String path, Object body, String authToken){
        var request = HttpRequest.newBuilder()
                .uri(URI.create(serverUrl + path))
                .method(method, makeRequestBody(body));
        if(body != null){
            request.setHeader("Content-Type", "application/json");
        }if(authToken != null){
            request.setHeader("Authorization", authToken);
        }
        return request.build();
    }

    private HttpRequest.BodyPublisher makeRequestBody(Object body){
        if(body != null){
            return HttpRequest.BodyPublishers.ofString(new Gson().toJson(body));
        } else{
            return HttpRequest.BodyPublishers.noBody();
        }
    }

    private HttpResponse<String> sendRequest(HttpRequest request) throws ServerError {
        try{
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch(Exception e){
            throw new ServerError("Unknown Server Error");
        }
    }

    private <T> T handleResponse(HttpResponse<String> response, Class<T> responseClass) throws ResponseException{
        var status = response.statusCode();
        if(!isSuccesful(status)){
            if(status == 500){
                throw new ServerError("Unknown Server Error");
            } else if(status == 401){
                throw new UnauthorizedError("Unauthorized");
            } else if (status == 403) {
                throw new NameTakenError("Name already taken");
            } else if(status == 400){
                throw new GameNotFoundError("Game not found");
            } else {
                throw new ResponseException("Unknown Client Error");
            }
        }

        if(responseClass != null){
            return new Gson().fromJson(response.body(), responseClass);
        }

        return null;
    }

    private boolean isSuccesful(int statusCode){
        return statusCode / 100 == 2;
    }

    public void registerObserver(Observer obs){
        obs.notify(new ServerMessage(ServerMessage.ServerMessageType.NO_SOCKET));
    }

}
