package chess;

import java.util.Objects;

/**
 * Represents moving a chess piece on a chessboard
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */
public class ChessMove {

    private final ChessPosition startPos;
    private final ChessPosition endPos;
    private final ChessPiece.PieceType promotionPiece;


    public ChessMove(ChessPosition startPosition, ChessPosition endPosition,
                     ChessPiece.PieceType promotionPiece) {
        this.startPos = startPosition;
        this.endPos = endPosition;
        this.promotionPiece = promotionPiece;
    }

    /**
     * @return ChessPosition of starting location
     */
    public ChessPosition getStartPosition() {
        return startPos;
    }

    /**
     * @return ChessPosition of ending location
     */
    public ChessPosition getEndPosition() {
        return endPos;
    }

    /**
     * Gets the type of piece to promote a pawn to if pawn promotion is part of this
     * chess move
     *
     * @return Type of piece to promote a pawn to, or null if no promotion
     */
    public ChessPiece.PieceType getPromotionPiece() {
        return promotionPiece;
    }

    public static ChessMove fromString(String str){
        String[] lines = str.split("\n");
        if(lines[0].length() != 6 && !lines[1].startsWith("Promotion:")){
            throw new IllegalArgumentException(str + " Does not represent a ChessMove");
        }

        return new ChessMove(
                ChessPosition.fromString(lines[0].substring(0,2)),
                ChessPosition.fromString(lines[0].substring(4,6)),
                lines[1].substring(10).isBlank() ? null :
                        ChessPiece.PieceType.valueOf(lines[1].substring(10))
        );


    }

    @Override
    public String toString(){
        return getStartPosition() + "->" + getEndPosition() + "\nPromotion: " + promotionPiece;
    }

    @Override
    public boolean equals(Object oMv){
        if(oMv == this){
            return true;
        }
        else if(oMv != null && oMv.getClass() == getClass()){
            return oMv.toString().equals(toString());
        }

        return false;
    }

    @Override
    public int hashCode(){
        return 19 * Objects.hashCode(toString());
    }
}
