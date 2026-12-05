package server.websocket;

import com.google.gson.Gson;
import org.slf4j.LoggerFactory;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/*
 Note from Broderick Johnson: Source -v
 https://github.com/softwareconstruction240/petshop/blob/main/server/src/main/server/websocket/ConnectionManager.java
 */


/**
 *
 * Tracks which visitor is on each connection and broadcasts notifications to them.
 * Broadcasting is best effort: a failed connection is dropped and never stops the others.
 */
public class ConnectionManager {
    private static final org.slf4j.Logger log = LoggerFactory.getLogger(ConnectionManager.class);
    private final Map<Integer, ArrayList<Connection>> games = new ConcurrentHashMap<>();

    static Logger logger;

    static {
        logger = Logger.getLogger(ConnectionManager.class.getName());
        logger.setLevel(Level.INFO);
    }


    public void add(Connection connection, Integer gameID) {
        logger.fine("Adding connection to gameID: " + gameID);
        if(!games.containsKey(gameID)){
            games.put(gameID, new ArrayList<>());
        }
        games.get(gameID).add(connection);

    }


    public void remove(Connection connection, Integer gameID) {
        games.get(gameID).remove(connection);
    }

    public void removeAll(Connection connection){
        for(ArrayList<Connection> connections : games.values()){
            connections.remove(connection);
        }
    }

    public void broadcastAll(Integer gameID, ServerMessage notification) {
        broadcastAll(gameID, null, notification);
    }

    public void broadcastAll(Integer gameID, Connection excludeConnection, ServerMessage notification) {
        logger.fine("Broadcasting to All.\nExclusion: " + (excludeConnection != null) + "\ngameID: " + gameID +
                "\nmessage: " + notification.getServerMessageType() + "\ngameSize: " + games.get(gameID).size());

        String msg = new Gson().toJson(notification);
        for (Connection connection : games.get(gameID)) {
            if (connection.equals(excludeConnection)) {
                continue;
            }
            if (!connection.isOpen()) {
                this.remove(connection, gameID);
                continue;
            }
            try {
                logger.finer(msg);
                connection.send(msg);
            } catch (IOException ex) {
                this.remove(connection, gameID);
            }
        }
    }
}
