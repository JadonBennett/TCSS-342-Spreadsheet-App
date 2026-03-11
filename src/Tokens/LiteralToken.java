package src.Tokens;

/**
 * Represents the numerical constant, or a number of the spreadsheet
 * formula. For example, for the formula "5 + B3," the "5" is what
 * being represented as the literal token.
 *
 * @author Marc-Ian
 */
public class LiteralToken extends Token {

    /** The integer value of the token **/
    private int myValue;

    /**
     * Constructor for the class with a given value.
     * @param theValue the integer value for the token
     */
    public LiteralToken(final int theValue) {
        myValue = theValue;
    }

    /**
     * Returns the value of the token.
     *
     * @return the integer value
     */
    public int getValue() {
        return myValue;
    }

    /**
     * Sets the value for the token
     *
     * @param theValue the integer value
     */
    public void setValue(int theValue) {
        myValue = theValue;
    }

    @Override
    public String toString() {
        return Integer.toString(myValue);
    }
}
