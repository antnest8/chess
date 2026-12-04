package server.websocket;

import com.google.gson.Gson;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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
    private final Map<String, ArrayList<Connection>> users = new ConcurrentHashMap<>();

    public void add(Connection connection, String gameName) {
        if(!users.containsKey(gameName)){
            users.put(gameName, new ArrayList<>());
        }else {
            users.get(gameName).add(connection);
        }
    }


    public void remove(Connection connection, String gameName) {
        users.get(gameName).remove(connection);
    }

    //add a removeAll function for broken connections

    public void broadcastAll(String gameName, ServerMessage notification) {
        broadcastAll(gameName, null, notification);
    }

    public void broadcastAll(String gameName, Connection excludeConnection, ServerMessage notification) {
        String msg = new Gson().toJson(notification);
        for (Connection connection : users.get(gameName)) {
            if (connection.equals(excludeConnection)) {
                continue;
            }
            if (!connection.isOpen()) {
                this.remove(connection, gameName);
                continue;
            }
            try {
                connection.send(msg);
            } catch (IOException ex) {
                this.remove(connection, gameName);
            }
        }
    }
}
