package ui;

public class ConsoleRendererTests {
    public static void main(String[] args){
        ConsoleRenderer renderer = new ConsoleRenderer();

        System.out.print(EscapeSequences.ERASE_SCREEN
                + "Last Notification:" + EscapeSequences.SET_TEXT_COLOR_BLUE + " <user> joined your game!"
                + EscapeSequences.RESET_TEXT_COLOR
                + "\n\nChessClient" +  EscapeSequences.WHITE_PAWN +"(User: " + EscapeSequences.SET_TEXT_ITALIC + "no user" + EscapeSequences.RESET_TEXT_ITALIC
                + ") >>"
        );

    }

}
