package model;

import chess.ChessGame;

public record SavedGame(String currentTurn, String board) {
    public ChessGame rehydrate(){
        return new ChessGame(currentTurn, board);
    }

    static public SavedGame save(ChessGame game){
        return new SavedGame(game.getTeamTurn().toString(), game.getBoard().toString());
    }
}
