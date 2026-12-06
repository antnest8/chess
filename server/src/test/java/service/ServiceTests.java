package service;
import chess.ChessGame;
import chess.ChessMove;
import com.google.gson.Gson;
import dataaccess.exceptions.DataAccessException;
import dataaccess.exceptions.GameSpaceTaken;
import dataaccess.exceptions.LoginIncorrect;
import dataaccess.exceptions.UsernameTakenException;
import model.AuthData;
import model.GameData;
import model.SavedGame;
import org.junit.jupiter.api.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ServiceTests {
    private static ChessService svc;
    //common strings
    private final static String NEW_USER = "{\"username\": \"username\",  \"password\": \"password\",  " +
                                                "\"email\": \"email\"}";
    private final static String LOGIN_REQ = "{\"username\": \"preUsername\",  \"password\": \"prePassword\"}";
    private final static String NEW_GAME = "{\"gameName\": \"gameName\"}";
    private final static String JOIN_GAME_WHITE = "{\"playerColor\": \"WHITE\",\"gameID\": 1}";
    private final static String JOIN_GAME_BLACK = "{\"playerColor\": \"BLACK\",\"gameID\": 1}";
    private static final SavedGame GAME_START = new SavedGame("WHITE", new ChessGame().getBoard().toString());

    private AuthData existingAuth;

    @BeforeAll
    public static void init(){
        svc = new ChessService();
    }

    @BeforeEach
    public void setup(){
        svc.clear();

        try {
            existingAuth = new Gson().fromJson(svc.register("{\"username\": \"preUsername\",  " +
                    "\"password\": \"prePassword\",  \"email\": \"pre@email\"}"), AuthData.class);
        } catch (DataAccessException ex){
            Assertions.fail("Failure to register an existing user");
        }
    }

    @Test
    @Order(1)
    @DisplayName("Clear() works")
    public void clearTest(){
        svc.clear();
        try{
            AuthData newAuth = new Gson().fromJson(svc.register("{\"username\": \"preUsername\"," +
                    "  \"password\": \"prePassword\",  \"email\": \"pre@email\"}"), AuthData.class);
            Assertions.assertNotEquals(newAuth.authToken(), existingAuth.authToken());
        } catch (DataAccessException ex){
            Assertions.fail("Could not register existing user after clearing service. threw" + ex.getMessage());
        }
    }

    @Test
    @Order(2)
    @DisplayName("NewRegister Success")
    public void newRegisterTest(){
        try {
            svc.register(NEW_USER);
        } catch (DataAccessException ex){
            Assertions.fail("Attempting to register a new user threw: " + ex.getMessage());
        }
    }

    @Test
    @Order(3)
    @DisplayName("Double Register Failure")
    public void doubleRegisterTest(){
        try {
            svc.register(NEW_USER);
            Assertions.assertThrows(UsernameTakenException.class, () -> svc.register(NEW_USER));
        }  catch (DataAccessException ex){
            Assertions.fail("Was expecting a UsernameTakenException not a: " + ex.getMessage());
        }
    }

    @Test
    @Order(4)
    @DisplayName("Register Bad Request From Null")
    public void badRegisterTest(){
        Assertions.assertThrows(DataAccessException.class,
                () -> svc.register("{\"password\": \"password\",  \"email\": \"email\"}"),
                "permissive to null username");
        Assertions.assertThrows(DataAccessException.class,
                () -> svc.register("{\"username\": \"myUser\", \"email\": \"email\"}"),
                "permissive to null password");
        Assertions.assertThrows(DataAccessException.class,
                () -> svc.register("{\"username\": \"myUser\",  \"password\": \"password\"}"),
                "permissive to null email");
    }

    @Test
    @Order(5)
    @DisplayName("Register Bad Request From Null")
    public void badBlankRegisterTest(){
        Assertions.assertThrows(DataAccessException.class,
                () -> svc.register("{\"username\": \"\", \"password\": \"password\",  \"email\": \"email\"}"),
                "permissive to null username");
        Assertions.assertThrows(DataAccessException.class,
                () -> svc.register("{\"username\": \"myUser\", \"password\": \"\t\",  \"email\": \"email\"}"),
                "permissive to null password");
        Assertions.assertThrows(DataAccessException.class,
                () -> svc.register("{\"username\": \"myUser\", \"password\": \"password\",  \"email\": \" \"}"),
                "permissive to null email");
    }

    @Test
    @Order(6)
    @DisplayName("Login Success and Failure")
    public void loginTest(){

        Assertions.assertDoesNotThrow(() -> {svc.login(LOGIN_REQ);}, "Failed to login.");
        svc.clear();
        Assertions.assertThrows(LoginIncorrect.class, () -> svc.login(LOGIN_REQ));

    }

    @Test
    @Order(7)
    @DisplayName("Login Bad Request Test")
    public void loginBadRequest(){
        Assertions.assertThrows(DataAccessException.class, () -> svc.login("{\"password\": \"password\"}"),
                "permissive to bad logins");
    }

    @Test
    @Order(8)
    @DisplayName("Test Logout")
    public void logoutTest(){
        svc.logout(existingAuth.authToken());
        Assertions.assertFalse(svc.tokenValid(existingAuth.authToken()), "authorization continues after logout");
    }

    @Test
    @Order(9)
    @DisplayName("Create Game No Errors")
    public void createGameBasicTest(){
        Assertions.assertDoesNotThrow(() -> {svc.createGame(NEW_GAME);}, "new game threw error");
    }

    @Test
    @Order(10)
    @DisplayName("Test listing a game")
    public void basicListGameTest(){
        try {
            int gameID = svc.createGame(NEW_GAME);
            var gameList = svc.listGames();
            Assertions.assertTrue(gameList.contains(
                    new GameData(gameID, null, null, "gameName", GAME_START)),
                    "could not find new game in gameList"
            );
            svc.clear();
            Assertions.assertTrue(svc.listGames().isEmpty(), "gameList not empty after clearing");
        } catch (DataAccessException ex){
            Assertions.fail("Unexpected Exception interrupted test: " + ex.getMessage());
        }
    }

    @Test
    @Order(11)
    @DisplayName("New Game bad request")
    public void newGameBadRequestTest(){
        Assertions.assertThrows(
                DataAccessException.class, ()-> svc.createGame(""), "permissive to bad new game request"
        );
    }

    @Test
    @Order(12)
    @DisplayName("Authentication Testing")
    public void authenticationTest(){
        try {
            Assertions.assertTrue(svc.tokenValid(
                    existingAuth.authToken()), "Authentication failed for existing user"
            );
            svc.logout(existingAuth.authToken());
            Assertions.assertFalse(svc.tokenValid(existingAuth.authToken()), "Auth successful after logout");
            AuthData newAuth = new Gson().fromJson(svc.login(LOGIN_REQ), AuthData.class);
            Assertions.assertTrue(svc.tokenValid(newAuth.authToken()), "Authentication failed for new login");
        } catch (DataAccessException ex){
            Assertions.fail("Unexpected Error interrupted tests: " + ex.getMessage());
        }
    }

    @Test
    @Order(13)
    @DisplayName("join chess game successful")
    public void joinGameSuccessBothColors(){
        try{
            svc.createGame(NEW_GAME);
            svc.joinGame(JOIN_GAME_WHITE, existingAuth.authToken());
            Assertions.assertTrue(svc.listGames().contains(new GameData(
                    1, "preUsername", null, "gameName", GAME_START)
            ), "joining white failed");
            svc.joinGame(JOIN_GAME_BLACK, existingAuth.authToken());
            Assertions.assertTrue(svc.listGames().contains(new GameData(
                    1, "preUsername", "preUsername", "gameName", GAME_START)
            ), "joining black failed");
        } catch (DataAccessException ex){
            Assertions.fail("Unexpected Error interrupted tests: " + ex.getMessage());
        }
    }

    @Test
    @Order(14)
    @DisplayName("Join Game color taken")
    public void joinGameFailureColorTaken(){
        try{
            svc.createGame(NEW_GAME);
            svc.joinGame(JOIN_GAME_WHITE, existingAuth.authToken());
            Assertions.assertThrows(
                    GameSpaceTaken.class, () -> svc.joinGame(JOIN_GAME_WHITE, existingAuth.authToken()),
                    "no error for white double joining"
            );
            svc.createGame(NEW_GAME);
            svc.joinGame("{\"playerColor\": \"BLACK\",\"gameID\": 2}", existingAuth.authToken());
            Assertions.assertThrows(
                    GameSpaceTaken.class,
                    () -> svc.joinGame("{\"playerColor\": \"BLACK\",\"gameID\": 2}", existingAuth.authToken()),
                    "no error for black double joining"
            );

        } catch (DataAccessException ex){
            Assertions.fail("Unexpected Error interrupted tests: " + ex.getMessage());
        }
    }

    @Test
    @Order(15)
    @DisplayName("Join Game Bad Request")
    public void joinGameBadRequest(){
        Assertions.assertDoesNotThrow(()->svc.createGame(NEW_GAME));
        Assertions.assertThrows(
                DataAccessException.class,
                ()->svc.joinGame("{\"playerColor\": \"WHITE\",\"gameID\": 2}",existingAuth.authToken()),
                "no error thrown for non-existent game"
        );
        Assertions.assertThrows(
                DataAccessException.class,
                ()->svc.joinGame("{\"playerColor\": \"WHI\",\"gameID\": 2}",existingAuth.authToken()),
                "no error thrown bad color"
        );
    }

    @Test
    @Order(16)
    @DisplayName("getGame success")
    public void getGameSuccess(){
        try {
            Assertions.assertEquals(1, svc.createGame(NEW_GAME));
            Assertions.assertEquals(new GameData(1, null,
                            null, "gameName", GAME_START, true),
                    svc.getGame(1));
        }catch (Exception e){
            Assertions.fail("Unexpected Exception: " + e.getMessage());
        }
    }

    @Test
    @Order(16)
    @DisplayName("getGame failure")
    public void getGameFailure(){
        try {
            Assertions.assertThrows(DataAccessException.class, ()->svc.getGame(3));
        }catch (Exception e){
            Assertions.fail("Unexpected Exception: " + e.getMessage());
        }
    }

    @Test
    @Order(19)
    @DisplayName("End game success")
    public void endGameSuccess(){
        try{
            svc.createGame(NEW_GAME);
            Assertions.assertDoesNotThrow(()-> svc.finishGame(1));
            Assertions.assertFalse(svc.getGame(1).running());
        }catch (Exception e){
            Assertions.fail("Unexpected Exception: " + e.getMessage());
        }
    }

    @Test
    @Order(18)
    @DisplayName("make move does what it should")
    public void makeMoveSuccess(){
        try{
            //will it let me do a legal move?
            svc.createGame(NEW_GAME);
            Assertions.assertTrue(svc.makeMove(ChessMove.fromString("B2->B4\nPromotion:"), svc.getGame(1)));

            //did it actually move?
            ChessGame expectedGame = new ChessGame();
            expectedGame.makeMove(ChessMove.fromString("B2->B4\nPromotion:"));
            Assertions.assertEquals(expectedGame, svc.getGame(1).game().rehydrate());

            //will it let me move out of turn?
            Assertions.assertFalse(svc.makeMove(ChessMove.fromString("A2->A4\nPromotion:"), svc.getGame(1)));

            //will it let me move on a finished game?
            svc.finishGame(1);
            Assertions.assertFalse(svc.makeMove(ChessMove.fromString("B2->B4\nPromotion:"), svc.getGame(1)));
        }catch (Exception e){
            Assertions.fail("Unexpected Exception: " + e.getMessage());
        }
    }
}
