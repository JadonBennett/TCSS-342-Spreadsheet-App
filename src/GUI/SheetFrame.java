package src.GUI;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Vector;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultCellEditor;
import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import src.Spreadsheet.Spreadsheet;
import src.Tokens.CellToken;
import src.Utility.Stack;
import src.Utility.Utilities;

/**
 * Manages the table grid, cell edits, formula/value
 * toggling, row/column operations, and right-click menus.
 *
 * @author Jadon Bennett
 */
public class SheetFrame extends JFrame {

    /** The Color for the table headers */
    private static final Color HEADER_COLOR = new Color(145, 197, 109);

    /** The maximum number of rows or columns allowed in the spreadsheet. */
    private static final int MAX_SIZE = 65536;

    /** The Spreadsheet object storing the data of the Spreadsheet */
    private Spreadsheet mySpreadsheet;

    /** The Scroll pane for the table */
    private JScrollPane myScrollPane;

    /** The table that allows the cells to be interacted with */
    private JTable myTable;

    /** The Header table for rows */
    private JTable myRowNumberTable;

    /** The table to store the numbered cells in the row header */
    private DefaultTableModel myRowNumberModel;

    /** The current active table to be used in JTable */
    private DefaultTableModel myTableModel;

    /** Prevents the TableModelListener from reacting to programmatic cell updates. */
    private boolean myUpdating = false;

    /** Tracks whether cells are displaying formulas or computed values. */
    private boolean myShowFormulas = false;

    /** Stored table listener so it can be reattached after the model rebuilds. */
    private TableModelListener myTableListener;

    /**
     * Constructs a SheetFrame with the given title and a default 700x700 spreadsheet.
     *
     * @param theName the window title
     */
    public SheetFrame(String theName) {
        super(theName);

        mySpreadsheet = new Spreadsheet(700);
        createComponents();

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        pack();
        clampToScreen();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    /**
     * Creates the components for the GUI
     * and places them inside the JFrame
     */
    private void createComponents() {

        buildScrollPane(mySpreadsheet.getNumRows(), mySpreadsheet.getNumColumns());
        add(myScrollPane);

        setJMenuBar(createMenuBar());

        myTableListener = e -> {

            // Checks if the table is being written to by
            // setAllData or refreshCells and prevents a loop.
            if (myUpdating) {
                return;
            }

            // Checks if the event is user input or not
            // and returns if it isn't.
            if (e.getType() != TableModelEvent.UPDATE) {
                return;
            }

            int row = e.getFirstRow();
            int col = e.getColumn();

            // Checks for the setAllDatas special Update event.
            if (row < 0 || col < 0) {
                return;
            }

            // Checks for potential edge out of bounds cases.
            if (row >= mySpreadsheet.getNumRows() || col >= mySpreadsheet.getNumColumns()) {
                return;
            }

            Object cellValue = myTableModel.getValueAt(row, col);
            String formula;
            if (cellValue == null) {
                formula = "";
            } else {
                formula = cellValue.toString().trim();
            }

            // Finds the CellToken and creates a stack for the formula
            CellToken cellToken = new CellToken(col, row);
            Stack formulaStack = Utilities.getFormula(formula);

            // if the formula contains data that can't be turned
            // into a token then it throws an error.
            if (formulaStack.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Invalid formula: \"" + formula + "\"",
                        "Formula Error", JOptionPane.ERROR_MESSAGE);
                refreshTable();
                return;
            }

            int[] changedIds = mySpreadsheet.changeCellFormula(cellToken, formula, formulaStack);
            if (changedIds == null) {
                JOptionPane.showMessageDialog(this,
                        "Cycle detected. Formula \"" + formula + "\" was not applied.",
                        "Cycle Error", JOptionPane.ERROR_MESSAGE);
                refreshTable();
                return;
            }
            refreshCells(changedIds);
        };

        attachListeners();
        refreshTable();
    }

    /**
     * Builds and configures a scroll pane containing a
     * table along with a row number header.
     *
     * @param numRows the number of rows in the table
     * @param numCols the number of columns in the table
     */
    private void buildScrollPane(int numRows, int numCols) {
        myTableModel = buildTableModel(numRows, numCols);

        myTable = new JTable(myTableModel);
        myTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        myTable.setCellSelectionEnabled(true);
        myTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        myTable.setPreferredScrollableViewportSize(myTable.getPreferredSize());

        myRowNumberModel = new DefaultTableModel(0, 1) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        for (int row = 0; row < numRows; row++) myRowNumberModel.addRow(new Object[]{row});

        myRowNumberTable = new JTable(myRowNumberModel);
        myRowNumberTable.setTableHeader(null);
        myTable.getTableHeader().setDefaultRenderer(headerRenderer());
        myRowNumberTable.setDefaultRenderer(Object.class, headerRenderer());

        myScrollPane = new JScrollPane(myTable);
        myScrollPane.setRowHeaderView(myRowNumberTable);
        updateRowHeaderWidth();

        JLabel cornerLabel = new JLabel();
        cornerLabel.setOpaque(true);
        cornerLabel.setBackground(HEADER_COLOR);
        cornerLabel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, HEADER_COLOR.darker()));
        myScrollPane.setCorner(JScrollPane.UPPER_LEFT_CORNER, cornerLabel);
    }

    /**
     * Hooks up the table listener, right-click menus,
     * and the formula editor to the current table.
     */
    private void attachListeners() {
        myTableModel.addTableModelListener(myTableListener);
        myTable.addMouseListener(popupTrigger(this::showCellPopup));
        myTable.getTableHeader().addMouseListener(popupTrigger(this::showColumnHeaderPopup));
        myRowNumberTable.addMouseListener(popupTrigger(this::showRowHeaderPopup));
        myTable.setDefaultEditor(Object.class, new DefaultCellEditor(new JTextField()) {
            @Override
            public Component getTableCellEditorComponent(
                    JTable table, Object value, boolean isSelected, int row, int column) {
                return super.getTableCellEditorComponent(
                        table, mySpreadsheet.getCellFormula(row, column), isSelected, row, column);
            }
        });
    }

    /**
     * Tears down the current scroll pane and builds a fresh one.
     * Called when the user creates a new spreadsheet via File.
     */
    private void rebuildScrollPane() {
        remove(myScrollPane);
        buildScrollPane(mySpreadsheet.getNumRows(), mySpreadsheet.getNumColumns());
        add(myScrollPane);
        attachListeners();
        refreshTable();
        pack();
        clampToScreen();
        revalidate();
        repaint();
    }

    /**
     * Shrinks the window if the table makes it larger than
     * half the screen size.
     */
    private void clampToScreen() {
        Dimension maxSize = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds().getSize();
        setMaximumSize(maxSize);
        setSize(Math.min(getWidth(), maxSize.width/2), Math.min(getHeight(), maxSize.height/2));
    }


    // Table helpers

    /**
     * Creates a blank table model with the given number of rows and columns.
     * Column headers are labeled A, B, C, and so on.
     *
     * @param rows the number of rows
     * @param cols the number of columns
     * @return the new table model
     */
    private static DefaultTableModel buildTableModel(int rows, int cols) {
        Object[] columnNames = new Object[cols];
        for (int col = 0; col < cols; col++) columnNames[col] = Utilities.columnToLabel(col);
        return new DefaultTableModel(new Object[rows][cols], columnNames);
    }

    /**
     * Returns a renderer that paints every header cell green.
     */
    private TableCellRenderer headerRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int col) {
                super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, col);
                setBackground(HEADER_COLOR);
                setHorizontalAlignment(JLabel.CENTER);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 1, HEADER_COLOR.darker()),
                        BorderFactory.createEmptyBorder(2, 5, 2, 5)));
                return this;
            }
        };
    }

    // Row operations

    /**
     * Inserts a blank row at the given position in the table
     * and updates the row number header.
     *
     * @param rowIndex the position to insert the row at
     */
    private void tableInsertRowAt(int rowIndex) {
        myTableModel.insertRow(rowIndex, new Object[myTableModel.getColumnCount()]);
        myRowNumberModel.insertRow(rowIndex, new Object[]{rowIndex});
        renumberRowHeaders(rowIndex + 1);
        updateRowHeaderWidth();
    }

    /**
     * Removes the row at the given position from the table and row number header.
     * Does nothing if only one row remains.
     *
     * @param rowIndex the position of the row to remove
     */
    private void tableDeleteRowAt(int rowIndex) {
        if (myTableModel.getRowCount() <= 1) return;
        myTableModel.removeRow(rowIndex);
        myRowNumberModel.removeRow(rowIndex);
        renumberRowHeaders(rowIndex);
        updateRowHeaderWidth();
    }

    /**
     * Updates the row number labels starting at the given row.
     * Called after a row is inserted or deleted.
     *
     * @param fromIndex the first row number to update
     */
    private void renumberRowHeaders(int fromIndex) {
        for (int row = fromIndex; row < myRowNumberModel.getRowCount(); row++) {
            myRowNumberModel.setValueAt(row, row, 0);
        }
    }

    /**
     * Resizes the row number column to fit the widest row number.
     * Called whenever a row is added or removed.
     */
    private void updateRowHeaderWidth() {
        int rows = myRowNumberModel.getRowCount();
        FontMetrics fontMetrics = myRowNumberTable.getFontMetrics(myRowNumberTable.getFont());
        int width = Math.max(35, fontMetrics.stringWidth(String.valueOf(rows - 1)) + 14);
        myRowNumberTable.getColumnModel().getColumn(0).setPreferredWidth(width);
        myRowNumberTable.setPreferredScrollableViewportSize(myRowNumberTable.getPreferredSize());
        revalidate();
    }

    // Column operations

    /**
     * Swaps in a new table model and reattaches the listener.
     *
     * @param newModel the replacement model
     */
    private void replaceTableModel(DefaultTableModel newModel) {
        myTableModel = newModel;
        myTable.setModel(newModel);
        myTableModel.addTableModelListener(myTableListener);
    }

    /**
     * Inserts a row at the given index after checking the MAX_SIZE cap.
     * Shows an error dialog and returns early if the cap is reached.
     *
     * @param rowIndex the position to insert the row at
     */
    private void guardedInsertRow(int rowIndex) {
        if (mySpreadsheet.getNumRows() >= MAX_SIZE) {
            JOptionPane.showMessageDialog(this, "Cannot exceed " + MAX_SIZE + " rows.", "Max Size Reached", JOptionPane.ERROR_MESSAGE);
            return;
        }
        mySpreadsheet.insertRow(rowIndex);
        tableInsertRowAt(rowIndex);
        refreshTable();
    }

    /**
     * Inserts a column at the given index after checking the MAX_SIZE cap.
     * Shows an error dialog and returns early if the cap is reached.
     *
     * @param colIndex the position to insert the column at
     */
    private void guardedInsertColumn(int colIndex) {
        if (mySpreadsheet.getNumColumns() >= MAX_SIZE) {
            JOptionPane.showMessageDialog(this, "Cannot exceed " + MAX_SIZE + " columns.", "Max Size Reached", JOptionPane.ERROR_MESSAGE);
            return;
        }
        menuInsertColumnAt(colIndex);
    }

    // Popup menus

    /**
     * Returns a mouse listener that calls the given handler
     * whenever a right-click menu is pressed.
     *
     * @param handler the action to run when a right-click occurs
     * @return a mouse listener for popup events
     */
    private MouseAdapter popupTrigger(Consumer<MouseEvent> handler) {
        return new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { if (e.isPopupTrigger()) handler.accept(e); }
            @Override public void mouseReleased(MouseEvent e) { if (e.isPopupTrigger()) handler.accept(e); }
        };
    }

    /**
     * Shows a right-click menu for the cell that was clicked.
     * The menu contains row and column operations.
     *
     * @param e the mouse event from the right-click
     */
    private void showCellPopup(MouseEvent e) {
        int row = myTable.rowAtPoint(e.getPoint());
        int col = myTable.columnAtPoint(e.getPoint());
        if (row < 0 || col < 0) return;
        myTable.setRowSelectionInterval(row, row);
        myTable.setColumnSelectionInterval(col, col);
        JPopupMenu popup = rowMenu(row);
        popup.addSeparator();
        addColumnItems(popup, col);
        popup.show(e.getComponent(), e.getX(), e.getY());
    }

    /**
     * Shows a right-click menu for the column header that was clicked.
     *
     * @param e the mouse event from the right-click
     */
    private void showColumnHeaderPopup(MouseEvent e) {
        int col = myTable.getTableHeader().columnAtPoint(e.getPoint());
        if (col < 0) return;
        JPopupMenu popup = new JPopupMenu();
        addColumnItems(popup, col);
        popup.show(e.getComponent(), e.getX(), e.getY());
    }

    /**
     * Shows a right-click menu for the row header that was clicked.
     *
     * @param e the mouse event from the right-click
     */
    private void showRowHeaderPopup(MouseEvent e) {
        int row = myRowNumberTable.rowAtPoint(e.getPoint());
        if (row < 0) return;
        rowMenu(row).show(e.getComponent(), e.getX(), e.getY());
    }

    /**
     * Creates a menu item with the given label that runs the given action when clicked.
     *
     * @param label  the text shown on the menu item
     * @param action the code to run when the item is clicked
     * @return the new menu item
     */
    private JMenuItem menuItem(String label, Runnable action) {
        JMenuItem item = new JMenuItem(label);
        item.addActionListener(e -> action.run());
        return item;
    }

    /**
     * Builds a popup menu with options to insert a row above,
     * insert a row below, or delete the given row.
     *
     * @param row the row the menu was opened on
     * @return the popup menu
     */
    private JPopupMenu rowMenu(int row) {
        JPopupMenu menu = new JPopupMenu();
        menu.add(menuItem("Insert Row Above", () -> guardedInsertRow(row)));
        menu.add(menuItem("Insert Row Below", () -> guardedInsertRow(row + 1)));
        menu.add(menuItem("Delete Row",       () -> { mySpreadsheet.deleteRow(row); tableDeleteRowAt(row); refreshTable(); }));
        return menu;
    }

    /**
     * Adds column insert and delete options to the given popup menu.
     *
     * @param menu the menu to add items to
     * @param col  the column the menu was opened on
     */
    private void addColumnItems(JPopupMenu menu, int col) {
        menu.add(menuItem("Insert Column Left",  () -> guardedInsertColumn(col)));
        menu.add(menuItem("Insert Column Right", () -> guardedInsertColumn(col + 1)));
        menu.add(menuItem("Delete Column",       () -> menuDeleteColumnAt(col)));
    }


    // Menu Bar Section

    /**
     * Creates a menu bar for the application, consisting of "File" and "View" menus.
     *
     * @return the newly created JMenuBar
     */
    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.add(createFileMenu());
        menuBar.add(createViewMenu());
        return menuBar;
    }

    /**
     * Builds the File menu with New, Open, Save, and Exit options.
     *
     * @return the File menu
     */
    private JMenu createFileMenu() {
        JMenu fileMenu = new JMenu("File");
        fileMenu.add(menuItem("New",  this::menuNew));
        fileMenu.add(menuItem("Open", this::menuOpenFile));
        fileMenu.add(menuItem("Save", this::menuSaveFile));
        fileMenu.addSeparator();
        fileMenu.add(menuItem("Exit", () -> System.exit(0)));
        return fileMenu;
    }

    /**
     * Opens a file chooser and loads the selected .dst file into the spreadsheet.
     */
    private void menuOpenFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("Spreadsheet (*.dst)", "dst"));
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            mySpreadsheet.readFromFile(fileChooser.getSelectedFile().getPath());
            rebuildScrollPane();
        }
        SwingUtilities.invokeLater(this::repaint);
    }

    /**
     * Opens a file chooser and saves the current spreadsheet to a .dst file.
     */
    private void menuSaveFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileNameExtensionFilter("Spreadsheet (*.dst)", "dst"));
        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            mySpreadsheet.saveToFile(fileChooser.getSelectedFile().getPath());
        }
        SwingUtilities.invokeLater(this::repaint);
    }

    /**
     * Builds the View menu with options to toggle formula display
     * and to add rows or columns.
     *
     * @return the View menu
     */
    private JMenu createViewMenu() {
        JMenu viewMenu = new JMenu("View");

        JRadioButtonMenuItem showValuesItem = new JRadioButtonMenuItem("Show Values", true);
        JRadioButtonMenuItem showFormulasItem = new JRadioButtonMenuItem("Show Formulas", false);
        ButtonGroup displayGroup = new ButtonGroup();
        displayGroup.add(showValuesItem);
        displayGroup.add(showFormulasItem);
        showValuesItem.addActionListener(e -> { myShowFormulas = false; refreshTable(); });
        showFormulasItem.addActionListener(e -> { myShowFormulas = true; refreshTable(); });

        JMenuItem addRowItem = menuItem("Add Row",    () -> guardedInsertRow(mySpreadsheet.getNumRows()));
        JMenuItem addColItem = menuItem("Add Column", () -> guardedInsertColumn(mySpreadsheet.getNumColumns()));

        viewMenu.add(showValuesItem);
        viewMenu.add(showFormulasItem);
        viewMenu.addSeparator();
        viewMenu.add(addRowItem);
        viewMenu.add(addColItem);
        return viewMenu;
    }


    // Menu actions

    /**
     * Opens a dialog asking for row and column counts,
     * then replaces the current spreadsheet with a new blank one.
     */
    private void menuNew() {
        JTextField rowsField = new JTextField(String.valueOf(mySpreadsheet.getNumRows()), 6);
        JTextField colsField = new JTextField(String.valueOf(mySpreadsheet.getNumColumns()), 6);

        JPanel panel = new JPanel(new GridLayout(2, 2, 8, 6));
        panel.add(new JLabel("Rows:"));
        panel.add(rowsField);
        panel.add(new JLabel("Columns:"));
        panel.add(colsField);

        int result = JOptionPane.showConfirmDialog(this, panel,
                "New Spreadsheet", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        int rows, cols;
        try {
            rows = Integer.parseInt(rowsField.getText().trim());
            cols = Integer.parseInt(colsField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Rows and columns must be integers.",
                    "Invalid Input", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (rows < 1 || cols < 1) {
            JOptionPane.showMessageDialog(this, "Rows and columns must be at least 1.",
                    "Invalid Input", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (rows > MAX_SIZE || cols > MAX_SIZE) {
            JOptionPane.showMessageDialog(this, "Rows and columns cannot exceed " + MAX_SIZE + ".",
                    "Invalid Input", JOptionPane.ERROR_MESSAGE);
            return;
        }

        mySpreadsheet = new Spreadsheet(rows, cols);
        rebuildScrollPane();
    }

    /**
     * Inserts a column at the given position in both the spreadsheet
     * and the visible table, then refreshes the display.
     *
     * @param colIndex the position to insert the column at
     */
    private void menuInsertColumnAt(int colIndex) {
        mySpreadsheet.insertColumn(colIndex);
        replaceTableModel(buildTableModel(myTableModel.getRowCount(), myTableModel.getColumnCount() + 1));
        refreshTable();
    }

    /**
     * Removes the column at the given position from both the spreadsheet
     * and the visible table, then refreshes the display.
     *
     * @param colIndex the position of the column to remove
     */
    private void menuDeleteColumnAt(int colIndex) {
        if (myTableModel.getColumnCount() <= 1) return;
        mySpreadsheet.deleteColumn(colIndex);
        replaceTableModel(buildTableModel(myTableModel.getRowCount(), myTableModel.getColumnCount() - 1));
        refreshTable();
    }


    // Refresh

    /**
     * Returns what to show in the cell at the given row and column.
     *
     * @param row the row index
     * @param col the column index
     * @return the value to display
     */
    private Object displayFor(int row, int col) {
        String formula = mySpreadsheet.getCellFormula(row, col);
        if (formula.isEmpty()) return "";
        if (myShowFormulas) return formula;
        if (mySpreadsheet.hasBadRefs(row, col)) return "#REF!";
        if (mySpreadsheet.hasEvalError(row, col)) return "#DIV/0!";
        return mySpreadsheet.getValue(row, col);
    }

    /**
     * Redraws every cell in the table using the current spreadsheet data.
     */
    private void refreshTable() {
        int rows = mySpreadsheet.getNumRows();
        int cols = mySpreadsheet.getNumColumns();
        Object[][] tableData = new Object[rows][cols];
        for (int row = 0; row < rows; row++)
            for (int col = 0; col < cols; col++)
                tableData[row][col] = displayFor(row, col);
        myUpdating = true;
        setAllData(tableData);
        myUpdating = false;
    }

    /**
     * Writes all values from the given 2D array into the table model
     * and triggers a single repaint.
     *
     * @param tableData the values to write.
     */
    @SuppressWarnings("unchecked")
    private void setAllData(Object[][] tableData) {
        /* There is a warning suppression here because Java doesn't like using a
        vector on raw objects. It wants me to use a specific type for the vector,
        but its easier to use the raw object. I was having issues with the GUI
        lagging and this was the best idea I could come up with at the time. */
        Vector<Vector<Object>> dataVector = (Vector<Vector<Object>>) (Vector<?>) myTableModel.getDataVector();
        for (int row = 0; row < tableData.length; row++) {
            Vector<Object> cellRow = dataVector.get(row);
            for (int col = 0; col < tableData[row].length; col++) {
                cellRow.set(col, tableData[row][col]);
            }
        }
        myTableModel.fireTableDataChanged();
    }

    /**
     * Updates only the cells whose values changed after a formula edit.
     *
     * @param changedIds cell IDs that have been changed through an edit.
     */
    private void refreshCells(int[] changedIds) {
        myUpdating = true;
        for (int cellId : changedIds) {
            int row = mySpreadsheet.rowFromId(cellId);
            int col = mySpreadsheet.colFromId(cellId);
            myTableModel.setValueAt(displayFor(row, col), row, col);
        }
        myUpdating = false;
    }
}
