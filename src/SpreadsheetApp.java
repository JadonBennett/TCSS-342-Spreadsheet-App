package src;

import javax.swing.SwingUtilities;
import src.GUI.SheetFrame;

/**
 * Entry point for the spreadsheet application.
 * Launches the Swing GUI on the Event Dispatch Thread.
 *
 * @author Jadon Bennett
 */
public class SpreadsheetApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SheetFrame("TCSS 342 Spreadsheet"));
    }
}
