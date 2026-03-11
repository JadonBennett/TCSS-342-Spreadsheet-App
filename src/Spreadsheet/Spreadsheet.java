package src.Spreadsheet;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import src.Parse.ExpressionTree;
import src.Tokens.CellToken;
import src.Utility.Stack;
import src.Utility.Utilities;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Grant Koenig
 * @author Jadon Bennett
 * Spreadsheet model holding a 2D grid of cell objects.
 * When a cell formula is updated, the spreadsheet
 * builds expression tree for new formula
 * builds graph between cells
 * <p>
 * topologically sorts cels to find a evaluation order
 * detects cycles and reverts changes when there is a cycle.
 */
public class Spreadsheet {

    /** A 2D Array that stores the cells in the Spreadsheet. */
    private Cell[][] myCells;

    /** The number of Rows in the Sheet. */
    private int myNumRows;

    /** The number of Columns in the Sheet. */
    private int myNumCols;

    /**
     * Maps a (row, col) cell location into a unique 1D id for graph alg.
     * @param theRow row
     * @param theColumn column
     * @return row * number of columns + column
     */
    private int id(int theRow, int theColumn) {
        return theRow * myNumCols + theColumn;
    }

    /**
     * Inverse of theId.
     * @param theId cell theId
     * @return row from a cell theId
     */
    public int rowFromId(int theId) {
        return theId / myNumCols;
    }

    /**
     * Inverse of theId.
     * @param theId cell theId
     * @return column from a cell theId
     */
    public int colFromId(int theId) {
        return theId % myNumCols;
    }

    /**
     * Constructs a rows x cols spreadsheet and
     * initializes all cells to formula 0.
     *
     * @param theRows number of theRows
     * @param theCols number of columns
     */
    public Spreadsheet(int theRows, int theCols) {
        myNumRows = theRows;
        myNumCols = theCols;
        myCells = new Cell[myNumRows][myNumCols];

        // Initialize each cell
        for (int row = 0; row < myNumRows; row++) {
            for (int col = 0; col < myNumCols; col++) {
                myCells[row][col] = new Cell();
            }
        }
    }

    /**
     * Constructs a square size x size spreadsheet.
     * @param size number of rows and columns
     */
    public Spreadsheet(int size) {
        this(size, size);
    }

    /**
     * Returns the number of Rows in the Sheet.
     *
     * @return the number of Rows.
     */
    public int getNumRows() {
        return myNumRows;
    }

    /**
     * Returns the number of Columns in the Sheet.
     *
     * @return the number of columns.
     */
    public int getNumColumns() {
        return myNumCols;
    }

    /**
     * Returns the formula string stored in a cell.
     *
     * @param theRow the row index.
     * @param theCol the column index.
     *
     * @return formula string, or empty string if out of bounds
     */
    public String getCellFormula(int theRow, int theCol) {

        // Checks for invalid indices
        if (theRow < 0 || theRow >= myNumRows || theCol < 0 || theCol >= myNumCols) {
            return "";
        }

        return myCells[theRow][theCol].getFormula();
    }

    /**
     * Inserts a new row at the specified index.
     *
     * @param theIndex the index for the row to be inserted.
     */
    public void insertRow(int theIndex) {
        Cell[][] newCells = new Cell[myNumRows + 1][myNumCols];

        if (theIndex >= 0) {
            System.arraycopy(myCells, 0, newCells, 0, theIndex);
        }
        
        for (int col = 0; col < myNumCols; col++) newCells[theIndex][col] = new Cell();

        if (myNumRows - theIndex >= 0) {
            System.arraycopy(myCells, theIndex, newCells,
                    theIndex + 1, myNumRows - theIndex);
        }
        myCells = newCells;
        myNumRows++;
        shiftAllRefs(theIndex, 1, Integer.MAX_VALUE, 0); // MAX_VALUE = skip column axis
    }

    /**
     * Deletes the row at the given index, shifting rows below up.
     * Does nothing if only one row remains.
     *
     * @param theIndex the index to delete
     */
    public void deleteRow(int theIndex) {
        if (myNumRows <= 1) {
            return;
        }

        shiftAllRefs(theIndex, -1, Integer.MAX_VALUE, 0); // MAX_VALUE = skip column axis

        Cell[][] newCells = new Cell[myNumRows - 1][myNumCols];

        if (theIndex >= 0) {
            System.arraycopy(myCells, 0, newCells, 0, theIndex);
        }
        if (myNumRows - (theIndex + 1) >= 0) {
            System.arraycopy(myCells, theIndex + 1, newCells,
                    theIndex, myNumRows - (theIndex + 1));
        }
        myCells = newCells;
        myNumRows--;
    }

    /**
     * Inserts a new empty column before the given index, shifting existing columns right.
     * @param theIndex the index to insert at
     */
    public void insertColumn(int theIndex) {
        int newColCount = myNumCols + 1;
        Cell[][] newCells = new Cell[myNumRows][newColCount];
        for (int row = 0; row < myNumRows; row++) {
            if (theIndex >= 0) System.arraycopy(myCells[row], 0, newCells[row], 0, theIndex);
            newCells[row][theIndex] = new Cell();
            if (myNumCols - theIndex >= 0) System.arraycopy(myCells[row],
                    theIndex, newCells[row], theIndex + 1, myNumCols - theIndex);
        }
        myCells = newCells;
        myNumCols = newColCount;
        shiftAllRefs(Integer.MAX_VALUE, 0, theIndex, 1); // MAX_VALUE = skip row axis
    }

    /**
     * Deletes the column at the given index, shifting columns to the right of it to the left.
     * If there is only one column in the spreadsheet, no action is performed.
     *
     * @param theIndex the index of the column to delete
     */
    public void deleteColumn(int theIndex) {
        if (myNumCols <= 1) return;
        shiftAllRefs(Integer.MAX_VALUE, 0, theIndex, -1); // MAX_VALUE = skip row axis
        int newColCount = myNumCols - 1;
        Cell[][] newCells = new Cell[myNumRows][newColCount];
        for (int row = 0; row < myNumRows; row++) {
            if (theIndex >= 0) System.arraycopy(myCells[row], 0, newCells[row], 0, theIndex);
            if (myNumCols - (theIndex + 1) >= 0)
                System.arraycopy(myCells[row], theIndex + 1, newCells[row],
                        theIndex, myNumCols - (theIndex + 1));
        }
        myCells = newCells;
        myNumCols = newColCount;
    }

    /**
     * Returns true if the last evaluation of this cell produced a runtime error.
     * Used to display #DIV/0! in value mode.
     * @param row row
     * @param col column
     * @return true if evaluation threw an ArithmeticException
     */
    public boolean hasEvalError(int row, int col) {
        return myCells[row][col].hasEvalError();
    }

    /**
     * Returns true if any cell reference in the formula points outside the sheet.
     * Used to display #REF! in value mode.
     * @param row row
     * @param col column
     * @return true if a bad reference exists
     */
    public boolean hasBadRefs(int row, int col) {
        ExpressionTree tree = myCells[row][col].getExpressionTree();
        if (tree == null || tree.getRoot() == null) return false;
        Stack refs = new Stack();
        tree.collectCellRefs(refs);
        while (!refs.isEmpty()) {
            CellToken ref = (CellToken) refs.topAndPop();
            if (ref.getRow() < 0 || ref.getRow() >= myNumRows ||
                    ref.getColumn() < 0 || ref.getColumn() >= myNumCols) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the value in a cell, or 0.
     * @param row row
     * @param col column
     * @return cells row and column value
     */
    public int getValue(int row, int col) {
        if (row < 0 || row >= myNumRows || col < 0 || col >= myNumCols) {
            return 0;
        }
        return myCells[row][col].getValue();
    }

    /**
     * Prints spreadsheet values as a simple table.
     */
    public void printValues() {
        System.out.print("  ");
        for (int col = 0; col < myNumCols; col++) {
            System.out.print(" " + (char)('A' + col) + " ");
        }
        System.out.println();

        for (int row = 0; row < myNumRows; row++) {
            System.out.printf("%-3d", row);
            for (int col = 0; col < myNumCols; col++) {
                System.out.printf("%2d ", myCells[row][col].getValue());
            }
            System.out.println();
        }
    }

    /**
     * Print's one cell stored formula.
     * @param cellToken cell with formula
     */
    public void printCellFormula(CellToken cellToken) {
        int row = cellToken.getRow();
        int col = cellToken.getColumn();
        if (row < 0 || row >= myNumRows || col < 0 || col >= myNumCols) {
            System.out.println("BadCell");
            return;
        }
        System.out.print(myCells[row][col].getFormula());
    }

    /**
     * Prints all cell's formula.
     */
    public void printAllFormulas() {
        for (int row = 0; row < myNumRows; row++) {
            for (int col = 0; col < myNumCols; col++) {
                CellToken cellToken = new CellToken(col, row);
                System.out.println(Utilities.printCellToken(cellToken) + ": " + myCells[row][col].getFormula());
            }
        }
    }

    /**
     * Updates cell's formula, recomputes all dependents, and returns which cells changed.
     * @param cellToken target cell to modify
     * @param inputFormula infix formula
     * @param expTreeTokenStack postfix token stack
     * @return Array of cell IDs whose value changed, or null if a cycle was detected
     */
    public int[] changeCellFormula(CellToken cellToken, String inputFormula, Stack expTreeTokenStack) {
        int row = cellToken.getRow();
        int col = cellToken.getColumn();

        // Validate target is inside bounds.
        if (row < 0 || row >= myNumRows || col < 0 || col >= myNumCols) {
            return null;
        }

        String oldFormula = myCells[row][col].getFormula();
        ExpressionTree oldTree = myCells[row][col].getExpressionTree();

        myCells[row][col].setFormula(inputFormula);

        ExpressionTree newTree = new ExpressionTree();
        newTree.buildExpressionTree(expTreeTokenStack);
        myCells[row][col].setExpressionTree(newTree);

        // TopoSort all cells; null means a cycle was introduced.
        int[] order = topologicalSort();
        if (order == null) {
            // Cycle detected — revert.
            myCells[row][col].setFormula(oldFormula);
            myCells[row][col].setExpressionTree(oldTree);
            return null;
        }

        // Evaluate in dependency order, tracking which cells changed value.
        List<Integer> changed = new ArrayList<>();
        for (int cellId : order) {
            int cellRow = rowFromId(cellId);
            int cellCol = colFromId(cellId);
            int oldValue = myCells[cellRow][cellCol].getValue();
            myCells[cellRow][cellCol].evaluate(this);
            if (myCells[cellRow][cellCol].getValue() != oldValue) {
                changed.add(cellId);
            }
        }
        // Always include the edited cell itself (formula display may have changed).
        int editedId = id(row, col);
        if (!changed.contains(editedId)) {
            changed.addFirst(editedId);
        }
        return changed.stream().mapToInt(Integer::intValue).toArray();
    }


    /**
     * Shifts all cell references in every expression tree after an insert/delete.
     *
     * @param rowStart references at or beyond this row are shifted
     * @param rowChange +1 for insert, -1 for delete, 0 to skip row
     * @param colStart references at or beyond this column are shifted
     * @param colChange +1 for insert, -1 for delete, 0 to skip column
     */
    private void shiftAllRefs(int rowStart, int rowChange, int colStart, int colChange) {
        for (int row = 0; row < myNumRows; row++) {
            for (int col = 0; col < myNumCols; col++) {
                ExpressionTree tree = myCells[row][col].getExpressionTree();
                if (tree == null || tree.getRoot() == null) continue;
                tree.shiftRefs(rowStart, rowChange, colStart, colChange);
                if (!myCells[row][col].getFormula().isEmpty()) {
                    myCells[row][col].setFormula(tree.toFormulaString());
                }
            }
        }
        int[] order = topologicalSort();
        if (order == null) return;
        for (int cellId : order) {
            myCells[rowFromId(cellId)][colFromId(cellId)].evaluate(this);
        }
    }

    /**
     * Computes topological ordering of all cells based on formula dependencies.
     * Edges are directed. If cycle, return null.
     * @return topological order
     */
    private int[] topologicalSort() {
        // Number of cells in sheet.
        int cellCount = myNumRows * myNumCols;

        // Adjacency list.
        Stack[] adj = new Stack[cellCount];

        // Number of incoming edges.
        int[] indeg = new int[cellCount];

        // Initialize adj list.
        for (int i = 0; i < cellCount; i++) {
            adj[i] = new Stack();
        }

        // Build dependency edges from expression tree.
        for (int row = 0; row < myNumRows; row++) {
            for (int col = 0; col < myNumCols; col++) {
                // Dependent.
                int depend = id(row, col);

                ExpressionTree tree = myCells[row][col].getExpressionTree();
                if (tree == null || tree.getRoot() == null) {
                    // No dependencies.
                    continue;
                }

                // Collect references used by this cell's formula.
                Stack refs = new Stack();
                tree.collectCellRefs(refs);

                // For each referenced cell ref, add an edge ref -> dependent.
                while (!refs.isEmpty()) {
                    CellToken ref = (CellToken) refs.topAndPop();
                    int refRow = ref.getRow();
                    int refCol = ref.getColumn();

                    // Safety measure for out of bounds.
                    if (refRow < 0 || refRow >= myNumRows || refCol < 0 || refCol >= myNumCols) {
                        continue;
                    }
                    // Source node in the dependency graph.
                    int source = id(refRow, refCol);
                    // referenced -> dependent.
                    adj[source].push(depend);
                    // dependent has one more prereq.
                    indeg[depend]++;
                }
            }
        }

        // BFS algorithm using a simple array-based queue.
        // Start with all nodes that have indegree 0.
        int[] queue = new int[cellCount];
        int head = 0;
        int tail = 0;

        // Enqueue all nodes with no prereqs.
        for (int i = 0; i < cellCount; i++) {
            if (indeg[i] == 0) {
                queue[tail++] = i;
            }
        }

        // Order will contain the topo ordering if no cycle exists.
        int[] order = new int[cellCount];
        int sortedCount = 0;

        // Process queue until empty.
        while (head < tail) {
            // Remove next ready node.
            int node = queue[head++];
            // Append it to order.
            order[sortedCount++] = node;

            // Remove node from the graph by decrementing indegree of neighbors.
            while (!adj[node].isEmpty()) {
                int neighbor = (Integer) adj[node].topAndPop();
                indeg[neighbor]--;
                // If neighbor has no remaining prereqs, its ready.
                if (indeg[neighbor] == 0) {
                    queue[tail++] = neighbor;
                }
            }
        }

        // If we didn't process all nodes, cycle exists.
        if (sortedCount != cellCount) {
            return null;
        }
        return order;
    }

    /**
     * Saves spreadsheet as dst (Data Structures Table) file.
     * @param fileName path to the output file
     */
    public void saveToFile(String fileName) {
        if (!fileName.endsWith(".dst")) {
            fileName += ".dst";
        }
        try (PrintWriter out = new PrintWriter(new FileWriter(fileName))) {

            // Write dimensions as the first line so they can be restored on open.
            out.println(myNumRows + " " + myNumCols);

            for (int row = 0; row < myNumRows; row++) {
                for (int col = 0; col < myNumCols; col++) {
                    String formula = myCells[row][col].getFormula();
                    if (formula != null && !formula.trim().isEmpty()) {
                        CellToken cellToken = new CellToken(col, row);
                        out.println(Utilities.printCellToken(cellToken) + "=" + formula);
                    }
                }
            }
        } catch (IOException e) {
            System.out.println("Error saving spreadsheet: " + e.getMessage());
        }
    }

    /**
     * Load spreadsheet formulas from dst (Data Structures Table) file and recomputes values.
     * @param fileName path to the input file
     */
    public void readFromFile(String fileName) {

        try (BufferedReader br = new BufferedReader(new FileReader(fileName))) {
            String line;

            // Read the dimension header "rows cols" and reinitialize the cell grid.
            line = br.readLine();
            int space = line.indexOf(' ');
            myNumRows = Integer.parseInt(line.substring(0, space));
            myNumCols = Integer.parseInt(line.substring(space + 1));
            myCells = new Cell[myNumRows][myNumCols];
            for (int row = 0; row < myNumRows; row++)
                for (int col = 0; col < myNumCols; col++)
                    myCells[row][col] = new Cell();

            while ((line = br.readLine()) != null) {
                line = line.trim();

                // Skip blanks.
                if (line.isEmpty()) {
                    continue;
                }

                int equals = line.indexOf('=');
                if (equals < 0) {
                    System.out.println("Missing '=': " + line);
                    continue;
                }

                String cellStr = line.substring(0, equals).trim();
                String formula = line.substring(equals + 1).trim();

                CellToken cellToken = new CellToken();
                Utilities.getCellToken(cellStr, 0, cellToken);

                // Validates its in bounds.
                if (cellToken.getRow() < 0 || cellToken.getRow() >= myNumRows || cellToken.getColumn() < 0 || cellToken.getColumn() >= myNumCols) {
                    System.out.println("Skipping out of bounds cell " + cellStr);
                    continue;
                }

                Stack postfix = Utilities.getFormula(formula);
                if (postfix.isEmpty()) {
                    System.out.println("Skipping bad formula " + cellStr + ": " + formula);
                    continue;
                }

                myCells[cellToken.getRow()][cellToken.getColumn()].setFormula(formula);
                ExpressionTree tree = new ExpressionTree();
                tree.buildExpressionTree(postfix);
                myCells[cellToken.getRow()][cellToken.getColumn()].setExpressionTree(tree);
            }
        } catch (IOException e) {
            System.out.println("Error reading spreadsheet: " + e.getMessage());
            return;
        }

        // Recompute once with topo sort. Detects cycles.
        int[] order = topologicalSort();
        if (order == null) {
            System.out.println("Cycle detected in file. Spreadsheet may not be valid.");
            return;
        }

        for (int id : order) {
            int row = rowFromId(id);
            int col = colFromId(id);
            myCells[row][col].evaluate(this);
        }
    }
}