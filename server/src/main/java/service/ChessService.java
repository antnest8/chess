package service;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import com.sun.jdi.InternalException;
import dataaccess.*;
import dataaccess.sql.DBAuthDAO;
import dataaccess.sql.DBGameDAO;
import dataaccess.sql.DBUserDAO;
import dataaccess.exceptions.DataAccessException;
import dataaccess.exceptions.GameSpaceTaken;
import dataaccess.exceptions.LoginIncorrect;
import model.*;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ChessService {
    private GameDAO gameData;
    private UserDAO userData;
    private AuthDAO authData;

    static Logger logger;

    static{
        logger = Logger.getLogger(ChessService.class.getName());
        logger.setLevel(Level.INFO);
    }

    public ChessService() {
        this.gameData = new DBGameDAO();
        this.userData = new DBUserDAO();
        this.authData = new DBAuthDAO();
    }

    public void clear(){
        gameData.clear();
        userData.clear();
        authData.clear();
    }

    public String register(String body) throws DataAccessException {
        try {
            UserData user = new Gson().fromJson(body, UserData.class);
            userData.createUser(user);
            AuthData auth = new AuthData(user.username(), UUID.randomUUID().toString());
            authData.addAuth(auth);
            return new Gson().toJson(auth);
        } catch(InternalException ex){
            throw ex;
        }catch(RuntimeException ex){
            throw new DataAccessException("Error: bad request");
        }
    }

    public String login(String body) throws DataAccessException {
        try {
            LoginAttempt login = new Gson().fromJson(body, LoginAttempt.class);
            if (userData.userPassCorrect(login)) {
                AuthData auth = new AuthData(login.username(), UUID.randomUUID().toString());
                authData.addAuth(auth);
                return new Gson().toJson(auth);
            } else {
                throw new LoginIncorrect("Error: unauthorized");
            }
        } catch(InternalException ex){
            throw ex;
        }catch (RuntimeException ex){
            throw new DataAccessException("Error: bad request");
        }
    }

    public void logout(String token){
        authData.deleteAuth(token);
    }

    public Collection<GameData> listGames(){
        return gameData.listGames();
    }

    public int createGame(String body) throws DataAccessException{
        try {
            var name = new Gson().fromJson(body, Map.class);
            return gameData.createGame(name.get("gameName").toString());
        } catch(InternalException ex){
            throw ex;
        }catch (RuntimeException ex){
            throw new DataAccessException("Error: bad request");
        }
    }

    public boolean tokenValid(String token){
        return authData.authValid(token);
    }

    public void joinGame(String body, String token) throws DataAccessException{
        var req = new Gson().fromJson(body, Map.class);
        try {
            var game = gameData.getGame((int) Float.parseFloat(req.get("gameID").toString()));
            String color = req.get("playerColor").toString();
            var auth = authData.getAuth(token);

            if (!color.equals("BLACK") && !color.equals("WHITE")) {
                throw new DataAccessException("Error: bad request");
            } else {
                if (color.equals("WHITE")) {
                    if (game.whiteUsername() != null) {
                        throw new GameSpaceTaken("Error: already taken");
                    }
                    gameData.updateGame(new GameData(game.gameID(), auth.username(), game.blackUsername(),
                            game.gameName(), game.game(), game.running()));
                } else if (color.equals("BLACK")) {
                    if (game.blackUsername() != null) {
                        throw new GameSpaceTaken("Error: already taken");
                    }
                    gameData.updateGame(new GameData(game.gameID(), game.whiteUsername(), auth.username(),
                            game.gameName(), game.game(), game.running()));
                }
            }
        }catch(InternalException ex){
            throw ex;
        }catch (RuntimeException ex){
            throw new DataAccessException("Error: bad request");
        }
    }

    public GameData getGame(int gameID) throws DataAccessException{
        try {
            return gameData.getGame(gameID);
        }catch(RuntimeException ex){
            throw new DataAccessException("Game not found");
        }
    }

    public boolean makeMove(ChessMove move, GameData gameInfo){
        if(!gameInfo.running()){
            logger.info("InvalidMove: Game has finished");
            return false;
        }
        try {
            ChessGame gameObj = gameInfo.game().rehydrate();
            gameObj.makeMove(move);

            gameData.updateGame(new GameData(gameInfo.gameID(), gameInfo.whiteUsername(), gameInfo.blackUsername(),
                    gameInfo.gameName(), SavedGame.save(gameObj), gameInfo.running()));
            return true;
        } catch (InvalidMoveException e) {
            logger.info("InvalidMove: " + e.getMessage());
            return false;
        }

    }

    public String isChecked(GameData gameInfo){
        ChessGame game = gameInfo.game().rehydrate();

        if(game.isInCheck(ChessGame.TeamColor.WHITE)){
            return "WHITE";
        }else if(game.isInCheck(ChessGame.TeamColor.BLACK)){
            return "BLACK";
        }else{
            return null;
        }
    }

    public String isInCheckmate(GameData gameInfo){
        ChessGame game = gameInfo.game().rehydrate();

        if(game.isInCheckmate(ChessGame.TeamColor.WHITE)){
            return "WHITE";
        }else if(game.isInCheckmate(ChessGame.TeamColor.BLACK)){
            return "BLACK";
        }else{
            return null;
        }
    }

    public boolean isPlayer(String authToken, int gameID){
        AuthData auth = authData.getAuth(authToken);
        GameData game = gameData.getGame(gameID);

        return auth.username().equals(game.blackUsername()) || auth.username().equals(game.whiteUsername());
    }

    public String getUsername(String authToken){
        AuthData auth = authData.getAuth(authToken);
        return auth.username();
    }

    public boolean isPlayersTurn(String authToken, int gameID){
        AuthData auth = authData.getAuth(authToken);
        GameData game = gameData.getGame(gameID);

        //if player
        if(auth.username().equals(game.blackUsername()) || auth.username().equals(game.whiteUsername())){

            ChessGame.TeamColor playerColor = auth.username().equals(game.blackUsername()) ?
                    ChessGame.TeamColor.BLACK : ChessGame.TeamColor.WHITE;
            //and player's color is the current turn
            return playerColor.equals(ChessGame.TeamColor.valueOf(game.game().currentTurn()));
        }
        return false;
    }

    public String getPlayerColor(String authToken, int gameID){
        AuthData auth = authData.getAuth(authToken);
        GameData game = gameData.getGame(gameID);

        if(isPlayer(authToken, gameID) ) {
            if (auth.username().equalsIgnoreCase(game.whiteUsername())){
                return "WHITE";
            } else{
                return "BLACK";
            }
        }

        return "";
    }

    public void finishGame(int gameID){
        gameData.finishGame(gameID);
    }

    public void leaveGame(String authToken, int gameID){
        AuthData auth = authData.getAuth(authToken);
        GameData game = gameData.getGame(gameID);

        if(auth.username().equals(game.whiteUsername())){
            gameData.updateGame(new GameData(gameID, null, game.blackUsername(),
                    game.gameName(), game.game(), game.running()));
        }
        if(auth.username().equals(game.blackUsername())){
            gameData.updateGame(new GameData(gameID, game.whiteUsername(), null,
                    game.gameName(), game.game(), game.running()));
        }
    }

}
