package chess;

import java.util.Map;
import java.util.Objects;

/**
 * Represents a single square position on a chess board
 * <p>
 * Note: You can add to this class, but you may not alter
 * signature of the existing methods.
 */
public class ChessPosition {

    private final int row;
    private final int col;
    private ChessPiece piece; //usually null

    public ChessPosition(int row, int col) {
        this.row = row;
        this.col = col;
    }

    /**
     * @return which row this position is in
     * 1 codes for the bottom row
     */
    public int getRow() {
        return this.row;
    }

    public char getColLetter(){
        return (char) ('a' - 1 + col);
    }

    /**
     * @return which column this position is in
     * 1 codes for the left column
     */
    public int getColumn() {
        return this.col;
    }


    public boolean hasPiece() {
        return piece != null;
    }

    public void addPiece(ChessPiece piece){
        this.piece = piece;
    }

    public ChessPiece getPiece(){
        return this.piece;
    }

    @Override
    public String toString(){
        return "" + getColLetter() + getRow();
    }

    public static ChessPosition fromString(String str){
        str = str.toLowerCase();
        if(str.length() != 2){
            throw new IllegalArgumentException(str + " does not represent a chess position");
        }
        if(!Character.isDigit(str.charAt(1)) || !Character.isAlphabetic(str.charAt(0))){
            throw new IllegalArgumentException(str + " does not represent a chess position");
        }
        return new ChessPosition(Character.getNumericValue(str.charAt(1)), (str.charAt(0) - 'a' + 1));
    }

    @Override
    public boolean equals(Object oPos){
        if(oPos == this){
            return true;
        }
        else if(oPos != null && oPos.getClass() == getClass()){
            return oPos.toString().equals(toString());
        }

        return false;
    }

    @Override
    public int hashCode(){
        return 13 * Objects.hashCode(toString());
    }

}
