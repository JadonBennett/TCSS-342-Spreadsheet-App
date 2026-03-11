package src.Spreadsheet;

import src.Parse.ExpressionTree;

/**
 * Represents a single cell in the spreadsheet.
 * Holds the raw formula string, its parsed expression tree,
 * and the computed integer value.
 * @author Jadon Bennett
 */
public class Cell {

    /** The unparsed string of the cells formula */
    private String formula;

    /** The calculated value of the formula */
    private int value;

    /** True if the last evaluation produced a runtime error (e.g. divide by zero) */
    private boolean hasEvalError;

    /** The expression tree for the formula */
    private ExpressionTree expressionTree;

    /**
     * Constructs a new Cell object with default values.
     * The formula is initialized to "", the value to 0,
     * and the expression tree is set to null.
     */
    public Cell() {
        formula = "";
        value = 0;
        expressionTree = null;
        hasEvalError = false;
    }

    /**
     * Retrieves the unparsed formula string of the cell.
     *
     * @return the formula string representing the cell's content.
     */
    public String getFormula() {
        return formula;
    }

    /**
     * Sets the formula string associated with this cell.
     *
     * @param theFormula the new formula string to be assigned to the cell.
     */
    public void setFormula(String theFormula) {
        formula = theFormula;
    }

    /**
     * Retrieves the computed integer value of the cell.
     *
     * @return the calculated value of the formula contained in the cell.
     */
    public int getValue() {
        return value;
    }

    /**
     * Sets the computed integer value of the cell.
     *
     * @param theValue the new integer value to be assigned to the cell.
     */
    public void setValue(int theValue) {
        value = theValue;
    }

    /**
     * Retrieves the expression tree associated with the cell's formula.
     *
     * @return an ExpressionTree representing the parsed structure of the cell's formula,
     *         or null if no expression tree has been defined.
     */
    public ExpressionTree getExpressionTree() {
        return expressionTree;
    }

    /**
     * Sets the expression tree for the cell's formula.
     *
     * @param theTree the ExpressionTree representing the parsed structure of
     *                the cell's formula. This tree is used to evaluate the
     *                formula and compute the cell's value.
     */
    public void setExpressionTree(ExpressionTree theTree) {
        expressionTree = theTree;
    }

    /** Returns true if the last evaluation produced a runtime error. */
    public boolean hasEvalError() {
        return hasEvalError;
    }

    public void evaluate(Spreadsheet theSpreadsheet) {
        hasEvalError = false;
        if (expressionTree == null) {
            value = 0;
        } else {
            try {
                value = expressionTree.evaluate(theSpreadsheet);
            } catch (ArithmeticException e) {
                hasEvalError = true;
                value = 0;
            }
        }
    }
}