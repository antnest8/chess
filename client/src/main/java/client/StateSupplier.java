package client;

import model.GameData;

public interface StateSupplier {
    public GameClient.GameState getState();
    public String getUsername();
    public GameData getGame();
}
