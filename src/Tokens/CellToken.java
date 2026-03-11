package src.Tokens;

/**
 * Represents a cell reference token for the spreadsheet formula.
 * For example, in the formula "5 + B3", it would be the "B3" that
 * would represent the CellToken at column 1 and row 3. A would be
 * considered as column 0.
 *
 * After Z is surpassed, the row would then be AA, AB, AC..., with
 * those values being incremented after 26 (i.e. AA = 26, AB = 27).
 *
 * @author Marc-Ian
 * @author Jadon Bennett
 */
public class CellToken extends Token {

    /** Constant for representing invalid cell reference */
    public static final int BadCell = -1;

    /** Column and row for the cell */
    private int myColumn;
    private int myRow;

    /**
     * Constructor for a class with an invalid row and column
     */
    public CellToken() {
        myColumn = BadCell;
        myRow = BadCell;
    }

    /**
     * Constructor for a class with a given column and row.
     *
     * @param theColumn the column index
     * @param theRow the row index
     */
    public CellToken(int theColumn, int theRow) {
        myColumn = theColumn;
        myRow = theRow;
    }

    /**
     * Returns the column number
     *
     * @return the column indexed number
     */
    public int getColumn() {
        return myColumn;
    }

    /**
     * Returns the row number
     *
     * @return the row indexed number
     */
    public int getRow() {
        return myRow;
    }

    /**
     * Sets the column number
     *
     * @param theColumn the number to set the column
     */
    public void setColumn(int theColumn) {
        myColumn = theColumn;
    }

    /**
     * Sets the row number
     *
     * @param theRow the number to set the row
     */
    public void setRow(int theRow) {
        myRow = theRow;
    }

}
