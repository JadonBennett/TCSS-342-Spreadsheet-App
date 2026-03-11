package src.Utility;

import src.Tokens.CellToken;
import src.Tokens.LiteralToken;
import src.Tokens.OperatorToken;
import src.Tokens.Token;

/**
 * @author Grant Koenig
 * Utility methods for parsing spreadsheet formulas and printing tokens/cell refs.
 */
public class Utilities {
    public static final int BadCell = -1;

    public static String printExpressionTreeToken(Token expTreeToken) {
        String returnString = "";

        switch (expTreeToken) {
            case OperatorToken operatorToken -> returnString = operatorToken.getOperator() + " ";
            case CellToken cellToken -> returnString = printCellToken(cellToken) + " ";
            case LiteralToken literalToken -> returnString = literalToken.getValue() + " ";
            case null, default -> {
                System.out.println("Error in printExpressionTreeToken.");
                System.exit(0);
            }
        }
        return returnString;
    }

    public static boolean isOperator(char ch) {
        return ((ch == OperatorToken.Plus) ||
                (ch == OperatorToken.Minus) ||
                (ch == OperatorToken.Mult) ||
                (ch == OperatorToken.Div) ||
                (ch == OperatorToken.Pow) ||
                (ch == OperatorToken.LeftParen));
    }

    public static int operatorPriority(char ch) {
        if (!isOperator(ch)) {
            System.out.println("Error in operatorPriority.");
            System.exit(0);
        }
        return switch (ch) {
            case OperatorToken.Plus, OperatorToken.Minus -> 0;
            case OperatorToken.Mult, OperatorToken.Div -> 1;
            case OperatorToken.Pow -> 2;
            case OperatorToken.LeftParen -> 3;
            default -> throw new IllegalArgumentException("Unknown operator: " + ch);
        };
    }

    /**
     * Parses a string to extract a cell reference token.
     *
     * If the input is invalid, sets the column and row of the CellToken to -1.
     *
     * @param inputString the string to parse for a cell reference
     * @param startIndex the index to begin parsing
     * @param cellToken the CellToken to store the parsed column and row values
     *
     * @return the index of the character following the cell reference
     */
    public static int getCellToken(String inputString, int startIndex, CellToken cellToken) {
        char currChar;
        int col = 0;
        int row = 0;
        int index = startIndex;

        if (startIndex < 0 || startIndex >= inputString.length()) {
            cellToken.setColumn(BadCell);
            cellToken.setRow(BadCell);
            return index;
        }

        while (index < inputString.length()) {
            currChar = inputString.charAt(index);
            if (!Character.isWhitespace(currChar)) {
                break;
            }
            index++;
        }
        if (index >= inputString.length()) {
            cellToken.setColumn(BadCell);
            cellToken.setRow(BadCell);
            return index;
        }
        currChar = inputString.charAt(index);
        if (!Character.isLetter(currChar)) {
            cellToken.setColumn(BadCell);
            cellToken.setRow(BadCell);
            return index;
        }
        // Column letters.
        while (index < inputString.length()) {
            currChar = inputString.charAt(index);
            if (!Character.isLetter(currChar)) {
                break;
            }
            char upperChar = Character.toUpperCase(currChar);
            col = (col * 26) + (upperChar - 'A' + 1);
            index++;
        }
        col -= 1;

        if (index >= inputString.length() || !Character.isDigit(inputString.charAt(index))) {
            cellToken.setColumn(BadCell);
            cellToken.setRow(BadCell);
            return index;
        }

        // Row digits.
        while (index < inputString.length()) {
            currChar = inputString.charAt(index);
            if (!Character.isDigit(currChar)) {
                break;
            }
            row = (row * 10) + (currChar - '0');
            index++;
        }
        cellToken.setColumn(col);
        cellToken.setRow(row);
        return index;
    }

    /**
     * Converts a column index to its label.
     *
     * @param col the column to convert
     * @return the string label
     */
    public static String columnToLabel(int col) {
        StringBuilder sb = new StringBuilder();
        int remaining = col + 1;
        while (remaining > 0) {
            sb.append((char) ('A' + (remaining - 1) % 26));
            remaining = (remaining - 1) / 26;
        }
        sb.reverse();
        return sb.toString();
    }

    /**
     * Converts the provided cellToken into a string of
     * the cell's column and row. If the cell's column or
     * row is invalid, it returns -1.
     *
     * @param cellToken the cellToken to be converted to a string
     * @return a string representation of the cell
     */
    public static String printCellToken(CellToken cellToken) {
        int col = cellToken.getColumn();
        int row = cellToken.getRow();
        if (col < 0 || row < 0) {
            return "BadCell";
        }

        return columnToLabel(col) + row;
    }

    /**
     * Converts an infix formula into a postfix token stack.
     * Returns an empty stack on parse error. Whitespace = 0.
     * @param formula infix notation
     * @return postfix token stack
     */
    public static Stack getFormula(String formula) {
        // Output stack.
        Stack returnStack = new Stack();

        // Treat blank input as 0.
        if (formula == null || formula.trim().isEmpty()) {
            returnStack.push(new LiteralToken(0));
            return returnStack;
        }

        boolean error = false;
        char ch = ' ';
        int literalValue;
        int index = 0;

        // true when '-' would be at the start, after operator, or after '('
        boolean negativePosition = true;

        // Operator stack.
        Stack operatorStack = new Stack();

        while (index < formula.length()) {
            // Skip whitespace.
            while (index < formula.length()) {
                ch = formula.charAt(index);
                if (!Character.isWhitespace(ch)) {
                    break;
                }
                index++;
            }

            if (index == formula.length()) {
                error = true;
                break;
            }


            if (negativePosition && ch == OperatorToken.Minus
                    && index + 1 < formula.length()
                    && Character.isDigit(formula.charAt(index + 1))) {
                index++;
                literalValue = 0;
                while (index < formula.length()) {
                    ch = formula.charAt(index);
                    if (Character.isDigit(ch)) {
                        literalValue = (literalValue * 10) + (ch - '0'); index++;
                    }
                    else {
                        break;
                    }
                }
                returnStack.push(new LiteralToken(-literalValue));
                negativePosition = false;
            } else if (isOperator(ch)) {
                while (!operatorStack.isEmpty()) {
                    OperatorToken stackOperator = (OperatorToken) operatorStack.top();
                    char topOp = stackOperator.getOperator();
                    if (topOp != OperatorToken.LeftParen &&
                            (stackOperator.priority() > operatorPriority(ch) ||
                                    (stackOperator.priority() == operatorPriority(ch) && ch != OperatorToken.Pow))) {
                        operatorStack.pop();
                        returnStack.push(stackOperator);
                    } else {
                        break;
                    }
                }
                operatorStack.push(new OperatorToken(ch));
                index++;
                negativePosition = true;
            } else if (ch == ')') {
                if (operatorStack.isEmpty()) {
                    error = true;
                    break;
                }
                OperatorToken stackOperator = (OperatorToken) operatorStack.topAndPop();
                while (stackOperator.getOperator() != OperatorToken.LeftParen) {
                    returnStack.push(stackOperator);
                    if (operatorStack.isEmpty()) {
                        error = true;
                        break;
                    }
                    stackOperator = (OperatorToken) operatorStack.topAndPop();
                }
                if (error) break; // unmatched ')' — abort outer loop
                index++;
                negativePosition = false;
            } else if (Character.isDigit(ch)) {
                literalValue = ch - '0';
                index++;
                while (index < formula.length()) {
                    ch = formula.charAt(index);
                    if (Character.isDigit(ch)) {
                        literalValue = (literalValue * 10) + (ch - '0');
                        index++;
                    } else {
                        break;
                    }
                }
                returnStack.push(new LiteralToken(literalValue));
                negativePosition = false;
            } else if (Character.isLetter(ch)) {
                CellToken cellToken = new CellToken(0, 0);
                index = getCellToken(formula, index, cellToken);
                if (cellToken.getRow() == BadCell || cellToken.getColumn() == BadCell) {
                    error = true;
                    break;
                } else {
                    returnStack.push(cellToken);
                }
                negativePosition = false;
            } else {
                error = true;
                break;
            }
        }
        // Pop remaining operations.
        while (!operatorStack.isEmpty()) {
            OperatorToken op = (OperatorToken) operatorStack.topAndPop();
            if (op.getOperator() == OperatorToken.LeftParen) {
                error = true;
                break;
            }
            returnStack.push(op);
        }
        if (error) {
            returnStack.makeEmpty();
        }
        return returnStack;
    }
}
