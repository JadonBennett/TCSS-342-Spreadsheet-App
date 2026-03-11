package src.Parse;

import src.Tokens.Token;

/**
 * Represents a node in a binary expression tree.
 * Each node contains a token, which could be an operator or an operand,
 * and may have references to left and right child nodes.
 */
public class ExpressionTreeNode {

    private Token myToken;

    private ExpressionTreeNode myLeft;
    private ExpressionTreeNode myRight;

    public ExpressionTreeNode(final Token theToken, final ExpressionTreeNode theLeftNode, final ExpressionTreeNode theRightNode) {
        myToken = theToken;
        myLeft = theLeftNode;
        myRight = theRightNode;
    }

    public Token getToken()
    {
        return myToken;
    }

    public ExpressionTreeNode getLeft()
    {
        return myLeft;
    }

    public ExpressionTreeNode getRight()
    {
        return myRight;
    }

}
