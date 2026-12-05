package server;

import com.google.gson.Gson;
import dataaccess.exceptions.DataAccessException;
import dataaccess.exceptions.GameSpaceTaken;
import dataaccess.exceptions.LoginIncorrect;
import dataaccess.exceptions.UsernameTakenException;
import io.javalin.*;
import io.javalin.http.Context;
import server.websocket.WebSocketHandler;
import service.ChessService;


import java.util.Map;

public class Server {

    private final Javalin javalin;
    private final ChessService service;
    private final WebSocketHandler webSocketHandler;

    public Server() {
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
                    ws.onConnect(webSocketHandler);
                    ws.onMessage(webSocketHandler);
                    ws.onClose(webSocketHandler);
                }))
                .exception(RuntimeException.class, this::runtimeHandler);

    }

    public int run(int desiredPort) {
        javalin.start(desiredPort);
        return javalin.port();
    }

    public void stop() {
        javalin.stop();
    }

    private void clear(Context ctx){
        service.clear();
        ctx.status(200);
    }

    private void register(Context ctx){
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
        if(authorized(ctx)){
            service.logout(ctx.header("Authorization"));
        }

    }

    private void listGames(Context ctx){
        if(authorized(ctx)){
            String res = new Gson().toJson(Map.of("games", service.listGames()));
            ctx.contentType("application/json");
            ctx.result(res);
        }
    }

    private void getGame(Context ctx){
        if(authorized(ctx)){
            try {
                String res = new Gson().toJson(Map.of("game",
                        service.getGame(Integer.parseInt(ctx.queryParam("id")))));
                ctx.contentType("application/json");
                ctx.result(res);
            } catch(DataAccessException ex){
                ctx.status(404);
                ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
            }
        }
    }

    private void createGame(Context ctx){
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
        if(!service.tokenValid(authToken)){
            ctx.contentType("application/json");
            ctx.status(401);
            ctx.result(new Gson().toJson(Map.of("message", "Error: Unauthorized")));
            return false;
        }else{
            return true;
        }
    }

    private void runtimeHandler(RuntimeException ex, Context ctx){
        ctx.status(500);
        ctx.result(new Gson().toJson(Map.of("message", ex.getMessage())));
    }

}
