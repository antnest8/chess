package ui;

import chess.*;
import model.GameData;
import model.SavedGame;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

public class BoardRenderer {
    private static final Map<ChessPiece.PieceType, String> PIECE_ICONS = Map.of(
            ChessPiece.PieceType.PAWN, EscapeSequences.WHITE_PAWN,
            ChessPiece.PieceType.BISHOP, EscapeSequences.WHITE_BISHOP,
            ChessPiece.PieceType.ROOK, EscapeSequences.WHITE_ROOK,
            ChessPiece.PieceType.KNIGHT, EscapeSequences.WHITE_KNIGHT,
            ChessPiece.PieceType.KING, EscapeSequences.WHITE_KING,
            ChessPiece.PieceType.QUEEN, EscapeSequences.WHITE_QUEEN);

    public static String renderHint(GameData gameInfo, String username, Collection<ChessMove> moves){
        StringBuilder boardStr = new StringBuilder();
        boolean isWhite = !username.equals(gameInfo.blackUsername());

        String[][] board = setBlankBoard();

        fillBoardWithHints(board, gameInfo.game().rehydrate().getBoard(), moves);

        flattenBoard(boardStr, board, isWhite);

        return boardStr.toString();
    }

    public static String render(GameData gameInfo, String username){
        StringBuilder boardStr = new StringBuilder();
        boolean isWhite = !username.equals(gameInfo.blackUsername());

        String[][] board = setBlankBoard();

        fillBoard(board, gameInfo.game().rehydrate().getBoard());

        flattenBoard(boardStr, board, isWhite);

        return boardStr.toString();
    }

    private static String numb(int num){
        return EscapeSequences.SET_BG_COLOR_DARK_GREY + EscapeSequences.RESET_TEXT_COLOR + " " + num + " " +
                EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.SET_BG_COLOR_DARK_GREY;
    }

    private static String[][] setBlankBoard(){
        String[][] board = {{EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_BG_COLOR_DARK_GREY + EscapeSequences.EMPTY,
                " a ", " b  ", " c ", " d  ", " e ", " f  ", " g ", " h  ",
                EscapeSequences.EMPTY + EscapeSequences.SET_BG_COLOR_DARK_GREY  + EscapeSequences.RESET_BG_COLOR},
                {EscapeSequences.RESET_BG_COLOR + numb(1) + EscapeSequences.RESET_BG_COLOR ,
                        null, null, null, null, null, null, null, null,
                        EscapeSequences.RESET_BG_COLOR + numb(1) + EscapeSequences.RESET_BG_COLOR},
                {EscapeSequences.RESET_BG_COLOR + numb(2) + EscapeSequences.RESET_BG_COLOR,
                        null, null, null, null, null, null, null, null,
                        EscapeSequences.RESET_BG_COLOR + numb(2) + EscapeSequences.RESET_BG_COLOR},
                {EscapeSequences.RESET_BG_COLOR + numb(3) + EscapeSequences.RESET_BG_COLOR,
                        null, null, null, null, null, null, null, null,
                        EscapeSequences.RESET_BG_COLOR + numb(3) + EscapeSequences.RESET_BG_COLOR},
                {EscapeSequences.RESET_BG_COLOR + numb(4) + EscapeSequences.RESET_BG_COLOR,
                        null, null, null, null, null, null, null, null,
                        EscapeSequences.RESET_BG_COLOR + numb(4) + EscapeSequences.RESET_BG_COLOR},
                {EscapeSequences.RESET_BG_COLOR + numb(5) + EscapeSequences.RESET_BG_COLOR,
                        null, null, null, null, null, null, null, null,
                        EscapeSequences.RESET_BG_COLOR + numb(5) + EscapeSequences.RESET_BG_COLOR},
                {EscapeSequences.RESET_BG_COLOR + numb(6) + EscapeSequences.RESET_BG_COLOR,
                        null, null, null, null, null, null, null, null,
                        EscapeSequences.RESET_BG_COLOR + numb(6) + EscapeSequences.RESET_BG_COLOR},
                {EscapeSequences.RESET_BG_COLOR + numb(7) + EscapeSequences.RESET_BG_COLOR,
                        null, null, null, null, null, null, null, null,
                        EscapeSequences.RESET_BG_COLOR + numb(7) + EscapeSequences.RESET_BG_COLOR},
                {EscapeSequences.RESET_BG_COLOR + numb(8) + EscapeSequences.RESET_BG_COLOR,
                        null, null, null, null, null, null, null, null,
                        EscapeSequences.RESET_BG_COLOR + numb(8) + EscapeSequences.RESET_BG_COLOR},
                {EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_BG_COLOR_DARK_GREY + EscapeSequences.EMPTY,
                        " a ", " b  ", " c ", " d  ", " e ", " f  ", " g ", " h  ",
                        EscapeSequences.EMPTY + EscapeSequences.SET_BG_COLOR_DARK_GREY  + EscapeSequences.RESET_BG_COLOR}};
        return board;
    }

    private static void fillBoard(String[][] board, ChessBoard boardObj){
        for(int j = 1; j < 9; j++){
            for(int i = 1; i < 9; i++){
                String background;
                String foreground;
                String icon;

                if((j + i) % 2 == 0){
                    background = EscapeSequences.SET_BG_COLOR_WHITE;
                } else{
                    background = EscapeSequences.SET_BG_COLOR_BLACK;
                }


                ChessPiece piece = boardObj.getPiece(new ChessPosition(j, i));
                if(piece == null){
                    foreground = EscapeSequences.RESET_TEXT_COLOR;
                    icon = EscapeSequences.EMPTY;
                } else {
                    if (piece.getTeamColor() == ChessGame.TeamColor.WHITE) {
                        foreground = EscapeSequences.SET_TEXT_COLOR_BLUE;
                    } else {
                        foreground = EscapeSequences.SET_TEXT_COLOR_RED;
                    }
                    icon = PIECE_ICONS.get(piece.getPieceType());
                }
                board[j][i] = background + foreground + icon;
            }
        }
    }

    private static void fillBoardWithHints(String[][] board, ChessBoard boardObj, Collection<ChessMove> moves){
        for(int j = 1; j < 9; j++){
            for(int i = 1; i < 9; i++){
                String background;
                String foreground;
                String icon;

                Collection<ChessPosition> moveEnds = new ArrayList<ChessPosition>();

                if(!moves.isEmpty()) {
                    for (ChessMove move : moves) {
                        moveEnds.add(move.getEndPosition());
                    }
                }

                if((j + i) % 2 == 0){
                    if(hasMove(j, i, moveEnds)){
                        background = EscapeSequences.SET_BG_COLOR_GREEN;
                    }
                    else {
                        background = EscapeSequences.SET_BG_COLOR_WHITE;
                    }

                } else{
                    if(hasMove(j, i, moveEnds)){
                        background = EscapeSequences.SET_BG_COLOR_DARK_GREEN;
                    }else {
                        background = EscapeSequences.SET_BG_COLOR_BLACK;
                    }
                }


                ChessPiece piece = boardObj.getPiece(new ChessPosition(j, i));
                if(piece == null){
                    foreground = EscapeSequences.RESET_TEXT_COLOR;
                    icon = EscapeSequences.EMPTY;
                } else {
                    if (piece.getTeamColor() == ChessGame.TeamColor.WHITE) {
                        foreground = EscapeSequences.SET_TEXT_COLOR_BLUE;
                    } else {
                        foreground = EscapeSequences.SET_TEXT_COLOR_RED;
                    }
                    icon = PIECE_ICONS.get(piece.getPieceType());
                }
                board[j][i] = background + foreground + icon;
            }
        }
    }

    private static boolean hasMove(int j, int i, Collection<ChessPosition> moves){
        ChessPosition position = new ChessPosition(j, i);
        return moves.contains(position);
    }

    private static void flattenBoard(StringBuilder boardStr, String[][] board, boolean isWhite){
        if(!isWhite){
            for(int j = 0; j < 10; j++){
                for(int i = 0; i < 10; i++){
                    boardStr.append(board[j][i]);
                }
                boardStr.append("\n");
            }
        }else{
            for(int j = 9; j > -1; j--){
                for(int i = 9; i > -1; i--){
                    boardStr.append(board[j][i]);
                }
                boardStr.append("\n");
            }
        }
        boardStr.append(EscapeSequences.RESET_BG_COLOR).append(EscapeSequences.RESET_TEXT_COLOR);
    }

}
