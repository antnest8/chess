package model;

public record GameData(int gameID, String whiteUsername, String blackUsername, String gameName, SavedGame game, boolean running) {
    public GameData {
        if(gameID == 0 || gameName == null){
            throw new BadDataRequest("gameData does not accept null for gameID or gameName");
        }
    }
    public GameData(int gameID, String whiteUsername, String blackUsername, String gameName, SavedGame game){
        this(gameID, whiteUsername, blackUsername, gameName, game, true);
    }
}
