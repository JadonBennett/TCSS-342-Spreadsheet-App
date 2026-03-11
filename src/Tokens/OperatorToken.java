package src.Tokens;

/**
 * Represents the operator of the spreadsheet
 * formula. For example, for the formula "5 + B3," the "+" is what
 * being represented as the operator token.
 *
 * @author Marc-Ian
 */
public class OperatorToken extends Token {

    /** Constants for the operators */
    public static final char Plus = '+';
    public static final char Minus = '-';
    public static final char Mult = '*';
    public static final char Div = '/';
    public static final char Pow = '^';
    public static final char LeftParen = '(';

    /** The character representing the token */
    private char myOperator;

    /**
     * Constructor for the class with a given operator char (either a
     * '+', '-'. '*', '/', or '(')
     * @param theOperator the operator char
     */
    public OperatorToken(char theOperator) {
        myOperator = theOperator;
    }

    /**
     * Returns the operator char
     *
     * @return the operator char
     */
    public char getOperator() {
        return myOperator;
    }

    /**
     * Sets the operator char
     *
     * @param theOperator the char to be set as the operator
     */
    public void setOperator(char theOperator) {
        myOperator = theOperator;
    }

    /**
     * Returns the priority of the operator token.
     * + and - have the lowest priority at 0
     * * and / have medium priority at 1
     * ^ has higher priority at 2
     * ( has the highest priority at 3
     *
     * @return priority of the operator (either 0, 1, 2, or 3).
     */
    public int priority() {
        return switch (myOperator) {
            case Plus, Minus -> 0;
            case Mult, Div -> 1;
            case Pow -> 2;
            case LeftParen -> 3;
            default -> {
                System.exit(0);
                yield -1;
            }
        };
    }

    @Override
    public String toString() {
        return Character.toString(myOperator);
    }
}
