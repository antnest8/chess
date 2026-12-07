package server;

import com.google.gson.Gson;
import dataaccess.exceptions.DataAccessException;
import dataaccess.exceptions.GameSpaceTaken;
import dataaccess.exceptions.LoginIncorrect;
import dataaccess.exceptions.UsernameTakenException;
import io.javalin.*;
import io.javalin.http.Context;
import org.slf4j.LoggerFactory;
import server.websocket.WebSocketHandler;
import service.ChessService;


import java.util.Map;
import java.util.logging.ConsoleHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Server {
    private static final org.slf4j.Logger log = LoggerFactory.getLogger(Server.class);
    static Logger logger = Logger.getLogger(Server.class.getName());

    private final Javalin javalin;
    private final ChessService service;
    private final WebSocketHandler webSocketHandler;

    public Server() {
        logger.setLevel(Level.INFO);

        ConsoleHandler handler = new ConsoleHandler();
        handler.setLevel(Level.INFO); //I'll just do this for now while debugging
        logger.addHandler(handler);
        logger.setUseParentHandlers(false);

        for (Handler h : Logger.getLogger("").getHandlers()) {
            h.setLevel(Level.INFO);
        }

        javalin = Javalin.create(config -> config.staticFiles.add("web"));
        this.service = new ChessService();
        webSocketHandler = new WebSocketHandler(service);

        // Register your endpoints and exception handlers here.
        javalin.delete("/db", this::clear)
                .post("/user", this::register)
                .post("/session", this::login)
                .delete("/session", this::logout)
                .get("/game", ctx -> {
                    if(ctx.queryParam("id") != null){
                        getGame(ctx);
                    }else{
                        listGames(ctx);
                    }
                })
                .post("/game", this::createGame)
                .put("/game", this::joinGame)
                .ws("/ws", (ws -> {
                    ws.onConnect(webSocketHandler::handleConnect);
                    ws.onMessage(webSocketHandler::handleMessage);
                    ws.onClose(webSocketHandler::handleClose);
                }))
                .exception(RuntimeException.class, this::runtimeHandler);

    }

    public int run(int desiredPort) {
        logger.fine("Server starting up...");
        javalin.start(desiredPort);
        return javalin.port();
    }

    public void stop() {
        logger.fine("Server shutting down...");
        javalin.stop();
    }

    private void clear(Context ctx){
        logger.fine("Clear endpoint hit.");
        service.clear();
        ctx.status(200);
    }

    private void register(Context ctx){
        logger.fine("Register endpoint hit.");
        try{
            ctx.result(service.register(ctx.body()));
        } catch (UsernameTakenException ex){
            ctx.status(403);
            ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
        } catch (DataAccessException ex) {
            ctx.status(400);
            ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
        }
    }

    private void login(Context ctx){
        logger.fine("login endpoint hit.");
        try{
            String res = service.login(ctx.body());
            ctx.result(res);
        } catch (LoginIncorrect ex){
            ctx.status(401);
            ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
        } catch (DataAccessException ex){
            ctx.status(400);
            ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
        }
    }
    private void logout(Context ctx){
        logger.fine("logout endpoint hit.");

        if(authorized(ctx)){
            service.logout(ctx.header("Authorization"));
        }

    }

    private void listGames(Context ctx){
        logger.fine("listGames endpoint hit.");


        if(authorized(ctx)){
            String res = new Gson().toJson(Map.of("games", service.listGames()));
            ctx.contentType("application/json");
            ctx.result(res);
        }
    }

    private void getGame(Context ctx){
        logger.fine("getGame endpoint hit.");

        if(authorized(ctx)){
            try {
                String res = new Gson().toJson(service.getGame(Integer.parseInt(ctx.queryParam("id"))));
                ctx.contentType("application/json");
                ctx.result(res);
            } catch(DataAccessException ex){
                ctx.status(404);
                ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
            }
        }
    }

    private void createGame(Context ctx){
        logger.fine("createGame endpoint hit.");

        if(authorized(ctx)){
            try{
                ctx.result(new Gson().toJson(Map.of("gameID", service.createGame(ctx.body()))));
            } catch (DataAccessException ex){
                ctx.status(400);
                ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
            }
        }
    }
    private void joinGame(Context ctx){
        logger.fine("joinGame endpoint hit.");

        if(authorized(ctx)){
            try{
                service.joinGame(ctx.body(), ctx.header("Authorization"));
            } catch (GameSpaceTaken ex){
                ctx.status(403);
                ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
            } catch(DataAccessException ex){
                ctx.status(400);
                ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
            }
        }
    }

    private boolean authorized(Context ctx){
        String authToken = ctx.header("Authorization");
        logger.finer("Authorizing " + authToken);

        if(!service.tokenValid(authToken)){
            ctx.contentType("application/json");
            ctx.status(401);
            ctx.result(new Gson().toJson(Map.of("message", "Error: Unauthorized")));

            logger.info("Authorization attempt failed.");
            return false;
        }else{
            return true;
        }
    }

    private void runtimeHandler(RuntimeException ex, Context ctx){
        logger.warning("Server Error!: " + ex.getMessage());
        logger.fine(ex.getStackTrace().toString());

        ctx.status(500);
        ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
    }

}
