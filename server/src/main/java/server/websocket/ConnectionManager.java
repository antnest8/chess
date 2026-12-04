package server.websocket;

import com.google.gson.Gson;
import webSocketMessages.Notification;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*
 Note from Broderick Johnson: Source -v
 https://github.com/softwareconstruction240/petshop/blob/main/server/src/main/server/websocket/ConnectionManager.java
 */


/**
 * Tracks which visitor is on each connection and broadcasts notifications to them.
 * Broadcasting is best effort: a failed connection is dropped and never stops the others.
 */
public class ConnectionManager {
    private final Map<Connection, String> visitors = new ConcurrentHashMap<>();

    public void add(Connection connection, String visitorName) {
        visitors.put(connection, visitorName);
    }

    /**
     * @return the visitor's name, or null if the connection never entered
     */
    public String remove(Connection connection) {
        return visitors.remove(connection);
    }

    public void broadcastAll(ServerMessage notification) {
        broadcastAll(null, notification);
    }

    public void broadcastAll(Connection excludeConnection, ServerMessage notification) {
        String msg = new Gson().toJson(notification);
        for (Connection connection : visitors.keySet()) {
            if (connection.equals(excludeConnection)) {
                continue;
            }
            if (!connection.isOpen()) {
                visitors.remove(connection);
                continue;
            }
            try {
                connection.send(msg);
            } catch (IOException ex) {
                visitors.remove(connection);
            }
        }
    }
}
