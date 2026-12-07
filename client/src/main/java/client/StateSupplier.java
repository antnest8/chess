package client;

public interface StateSupplier {
    public GameClient.GameState getState();
    public String getUsername();
}
