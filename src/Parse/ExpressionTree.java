package src.Parse;

import src.Spreadsheet.Spreadsheet;
import src.Tokens.CellToken;
import src.Tokens.LiteralToken;
import src.Tokens.OperatorToken;
import src.Tokens.Token;
import src.Utility.Stack;
import src.Utility.Utilities;

/**
 * @author Grant Koenig
 * @author Jadon Bennett
 * Binary expression tree representing a cell formula.
 * The tree can be built from a postfix token stack and then eval against a spreadsheet.
 * Literal tokens evaluate to their integer values; cell tokens read from the spreadsheet.
 * Operator tokens combine left/right subtree values
 */
public class ExpressionTree {

    /**
     * The Root of our Expression Tree
     */
    private ExpressionTreeNode root;

    /**
     * Print the root of the tree, helpful in debugging
     */
    public void printTree() {
        printTree(root, 0);
    }

    /**
     * Recursively prints the structure of a binary
     * expression tree starting from the given node.
     *
     * @param node the current node in the expression tree
     * @param depth the current depth of the node
     */
    private void printTree(ExpressionTreeNode node, int depth) {
        if (node == null) {
            return;
        }
        printTree(node.getRight(), depth + 1);
        for (int i = 0; i < depth; i++) {
            System.out.print("  ");
        }
        System.out.println(tokenToString(node.getToken()));
        printTree(node.getLeft(), depth + 1);
    }

    /**
     * Converts the specified token into its string representation.
     *
     * @param theToken the token to convert
     * @return the string representation of the token
     */
    private String tokenToString(Token theToken) {
        if (theToken instanceof LiteralToken) {
            return Integer.toString(((LiteralToken) theToken).getValue());
        }
        if (theToken instanceof CellToken ct) {
            return "Cell(" + ct.getColumn() + "," + ct.getRow() + ")";
        }
        if (theToken instanceof OperatorToken) {
            return Character.toString(((OperatorToken) theToken).getOperator());
        }
        return "<?>";
    }

    /**
     * Evaluates the expression tree.
     *
     * @param spreadsheet used to resolve CellToken references
     * @return computed integer value
     */
    public int evaluate(Spreadsheet spreadsheet) {
        return eval(root, spreadsheet);
    }

    private int eval(ExpressionTreeNode node, Spreadsheet spreadsheet) {
        if (node == null) {
            return 0;
        }
        Token token = node.getToken();
        if (token instanceof LiteralToken) {
            return ((LiteralToken) token).getValue();
        }
        if (token instanceof CellToken ct) {
            return spreadsheet.getValue(ct.getRow(), ct.getColumn());
        }

        if (token instanceof OperatorToken) {
            int a = eval(node.getLeft(), spreadsheet);
            int b = eval(node.getRight(), spreadsheet);
            char op = ((OperatorToken) token).getOperator();
            return switch (op) {
                case OperatorToken.Plus -> a + b;
                case OperatorToken.Minus -> a - b;
                case OperatorToken.Mult -> a * b;
                case OperatorToken.Pow -> intPow(a, b);
                case OperatorToken.Div -> a / b;
                default -> throw new IllegalArgumentException("Bad Operator: " + op);
            };
        }
        throw new IllegalArgumentException("Unknown token type");
    }

    public ExpressionTreeNode getRoot() {
        return root;
    }

    /**
     * Builds the expression tree from a postfix token stack.
     *
     * @param tokenStack postfix token stack
     */
    public void buildExpressionTree(Stack tokenStack) {
        // Root is built by consuming the postfix stack.
        root = getExpressionTree(tokenStack);
        // If tokens remain, error.
        if (!tokenStack.isEmpty()) {
            System.out.println("Error in BuildExpressionTree.");
        }
    }

    /**
     * Recursive helper method used by BuildExpressionTree.
     *
     * @param tokenStack postfix token stack
     * @return ExpressionTreeNode
     */
    private ExpressionTreeNode getExpressionTree(Stack tokenStack) {
        if (tokenStack.isEmpty()) {
            return null;
        }
        // Postfix build consumes tokens from the end.
        Token token = (Token) tokenStack.topAndPop();

        // Operand: leaf node.
        if (token instanceof LiteralToken || token instanceof CellToken) {
            return new ExpressionTreeNode(token, null, null);
        } else if (token instanceof OperatorToken) { // internal node with two children.
            ExpressionTreeNode rightSubtree = getExpressionTree(tokenStack);
            ExpressionTreeNode leftSubtree = getExpressionTree(tokenStack);
            return new ExpressionTreeNode(token, leftSubtree, rightSubtree);
        } else {
            return null;
        }
    }

    /**
     * Shifts CellToken references in the tree after a row or column insert/delete.
     *
     * @param rowStart Row index to start from
     * @param rowChange +1 for row insert, -1 for row delete, 0 to skip
     * @param colStart Col index to start from
     * @param colChange +1 for col insert, -1 for col delete, 0 to skip
     */
    public void shiftRefs(int rowStart, int rowChange, int colStart, int colChange) {
        shiftRefs(root, rowStart, rowChange, colStart, colChange);
    }

    private void shiftRefs(ExpressionTreeNode node, int rowIdx, int rowDelta, int colIdx, int colDelta) {
        if (node == null) return;
        if (node.getToken() instanceof CellToken ct) {
            if (rowDelta != 0 && ct.getRow() != CellToken.BadCell) {
                if (rowDelta < 0 && ct.getRow() == rowIdx) {
                    ct.setRow(CellToken.BadCell);
                    ct.setColumn(CellToken.BadCell);
                } else if (ct.getRow() >= rowIdx) {
                    ct.setRow(ct.getRow() + rowDelta);
                }
            }
            if (colDelta != 0 && ct.getColumn() != CellToken.BadCell) {
                if (colDelta < 0 && ct.getColumn() == colIdx) {
                    ct.setRow(CellToken.BadCell);
                    ct.setColumn(CellToken.BadCell);
                } else if (ct.getColumn() >= colIdx) {
                    ct.setColumn(ct.getColumn() + colDelta);
                }
            }
        }
        shiftRefs(node.getLeft(),  rowIdx, rowDelta, colIdx, colDelta);
        shiftRefs(node.getRight(), rowIdx, rowDelta, colIdx, colDelta);
    }

    /**
     * Turns the tree back to a formula string.
     * Parentheses are added only where needed based on operator priority.
     * Invalid cell references (BadCell) are rendered as "#REF!".
     *
     * @return formula string
     */
    public String toFormulaString() {
        if (root == null) return "0";
        return serialize(root, -1, false);
    }

    /**
     * Turns the given expression tree node into its corresponding string representation.
     * For invalid cell references, "#REF!" is returned.
     *
     * @param node the current expression tree node to turn into a string
     * @param parentPriority the priority of the parent operator
     * @param isRightChild indicates if the node is the right child of its parent
     * @return the string representation of the subtree rooted at the given node
     */
    private String serialize(ExpressionTreeNode node, int parentPriority, boolean isRightChild) {
        if (node == null) {
            return "0";
        }
        if (node.getToken() instanceof LiteralToken lt) {
            return Integer.toString(lt.getValue());
        }

        if (node.getToken() instanceof CellToken ct) {
            if (ct.getRow() == CellToken.BadCell){
                return "#REF!";
            } else {
                return Utilities.printCellToken(ct);
            }
        }

        if (node.getToken() instanceof OperatorToken operator) {
            int myPriority = operator.priority();
            String left  = serialize(node.getLeft(),  myPriority, false);
            String right = serialize(node.getRight(), myPriority, true);
            String inner = left + operator.getOperator() + right;
            boolean isPow = operator.getOperator() == OperatorToken.Pow;
            boolean needsParens = myPriority < parentPriority
                    || (myPriority == parentPriority && isRightChild && !isPow);

            if (needsParens){
                return "(" + inner + ")";
            } else {
                return inner;
            }
        }
        return "0";
    }

    /**
     * Collects CellToken references appearing anywhere in tree.
     *
     * @param out stack that will receive CellToken objects
     */
    public void collectCellRefs(Stack out) {
        collectCellRefs(root, out);
    }

    private void collectCellRefs(ExpressionTreeNode node, Stack out) {
        if (node == null) {
            return;
        }
        Token token = node.getToken();
        if (token instanceof CellToken) {
            out.push(token);
        }
        collectCellRefs(node.getLeft(), out);
        collectCellRefs(node.getRight(), out);
    }

    /**
     * Helper for exponent evaluation.
     * @param base base value
     * @param exp exponent
     * @return base raised to exp or throws IAE if exp is negative
     */
    private int intPow(int base, int exp) {
        if (exp < 0) {
            throw new IllegalArgumentException("Negative exponent not supported: " + exp);
        }
        int result = 1;
        for (int i = 0; i < exp; i++) {
            result *= base;
        }
        return result;
    }

}
