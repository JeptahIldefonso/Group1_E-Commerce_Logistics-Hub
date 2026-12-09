package com.group1.logistics.ui;

import com.group1.logistics.models.Product;
import com.group1.logistics.service.FulfillmentService;
import com.group1.logistics.service.OpResult;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableColumnModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class CatalogPanel extends JPanel {
    private final FulfillmentService service;
    private final MainFrame mainFrame;
    private final CatalogTableModel catalogTableModel;
    private boolean technicalDetails = false;

    private JTextField txtSearch;
    private JButton btnAddProduct;
    private JButton btnDeleteProduct;
    private JLabel lblTreeHeightBadge;

    private JLabel lblSortStatus;
    private JButton btnSortByCode;
    private JButton btnSortStockAsc;
    private JButton btnSortStockDesc;

    private JLabel lblPillAll;
    private JLabel lblPillHealthy;
    private JLabel lblPillAttention;
    private JLabel lblTableSummary;

    private JTable tblCatalog;
    private Product selectedProduct = null;
    private Timer searchDebounceTimer;

    public CatalogPanel(FulfillmentService service, MainFrame mainFrame) {
        this.service = service;
        this.mainFrame = mainFrame;
        this.catalogTableModel = new CatalogTableModel(service.getInventoryBst(), service);

        setLayout(new BorderLayout(0, 14));
        setBackground(UiTheme.BG_WINDOW);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        add(createPageHeader(), BorderLayout.NORTH);

        JPanel centerCard = new JPanel(new BorderLayout(0, 10));
        centerCard.setBackground(UiTheme.SURFACE);
        centerCard.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER_CARD, 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));

        JPanel topControls = new JPanel(new BorderLayout(0, 6));
        topControls.setOpaque(false);
        topControls.add(createToolbar(), BorderLayout.NORTH);
        topControls.add(createSortBar(), BorderLayout.SOUTH);

        centerCard.add(topControls, BorderLayout.NORTH);
        centerCard.add(createTable(), BorderLayout.CENTER);
        centerCard.add(createTableFooter(), BorderLayout.SOUTH);

        add(centerCard, BorderLayout.CENTER);

        updateFilterPills();
        updateSortUi();
        updateDeleteButtonState();
        SwingUtilities.invokeLater(() -> txtSearch.requestFocusInWindow());
    }

    public void setTechnicalDetails(boolean enabled) {
        this.technicalDetails = enabled;
        if (lblTreeHeightBadge != null) {
            lblTreeHeightBadge.setVisible(enabled);
            if (enabled) {
                lblTreeHeightBadge.setText(" BST Height: " + service.getInventoryBst().height() + " | Size: " + service.getInventoryBst().size() + " ");
            }
        }
        updateSortUi();
    }

    private JPanel createPageHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel leftBox = new JPanel();
        leftBox.setOpaque(false);
        leftBox.setLayout(new BoxLayout(leftBox, BoxLayout.Y_AXIS));

        JLabel lblTitle = new JLabel("Product Management");
        lblTitle.setFont(UiTheme.FONT_PAGE_TITLE);
        lblTitle.setForeground(UiTheme.TEXT_PRIMARY);

        JLabel lblSubtitle = new JLabel("Canonical inventory catalog entities, unit prices, and BST hierarchical indexing.");
        lblSubtitle.setFont(UiTheme.FONT_PAGE_SUBTITLE);
        lblSubtitle.setForeground(UiTheme.TEXT_MUTED);

        leftBox.add(lblTitle);
        leftBox.add(Box.createVerticalStrut(2));
        leftBox.add(lblSubtitle);
        header.add(leftBox, BorderLayout.WEST);

        lblTreeHeightBadge = new JLabel();
        lblTreeHeightBadge.setFont(UiTheme.FONT_BADGE);
        lblTreeHeightBadge.setOpaque(true);
        lblTreeHeightBadge.setBackground(new Color(0xEB, 0xF5, 0xFF));
        lblTreeHeightBadge.setForeground(new Color(0x1D, 0x4E, 0xD8));
        lblTreeHeightBadge.setBorder(new CompoundBorder(
                new LineBorder(new Color(0xBF, 0xDB, 0xFE), 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));
        lblTreeHeightBadge.setVisible(false);
        header.add(lblTreeHeightBadge, BorderLayout.EAST);

        return header;
    }

    private JPanel createToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 6, 0));

        JPanel pnlPills = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlPills.setOpaque(false);

        lblPillAll = createPill(UiTheme.SURFACE_ALT, UiTheme.BORDER, UiTheme.TEXT_PRIMARY);
        lblPillHealthy = createPill(new Color(0xDC, 0xFC, 0xE7), new Color(0xBB, 0xF7, 0xD0), new Color(0x16, 0x65, 0x34));
        lblPillAttention = createPill(new Color(0xFE, 0xF3, 0xC7), new Color(0xFD, 0xE6, 0x8A), new Color(0xB4, 0x53, 0x09));

        pnlPills.add(lblPillAll);
        pnlPills.add(lblPillHealthy);
        pnlPills.add(lblPillAttention);
        toolbar.add(pnlPills, BorderLayout.WEST);

        JPanel searchWrap = new JPanel(new GridBagLayout());
        searchWrap.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        txtSearch = new JTextField(10);
        txtSearch.setMinimumSize(new Dimension(70, 32));
        txtSearch.setPreferredSize(new Dimension(150, 32));
        txtSearch.setFont(UiTheme.FONT_REGULAR);
        txtSearch.setToolTipText("Search products by code or name (instant live highlight or press Enter)");
        UiTheme.installFocusRing(txtSearch);
        searchWrap.add(txtSearch, gbc);

        toolbar.add(searchWrap, BorderLayout.CENTER);

        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightBox.setOpaque(false);

        searchDebounceTimer = new Timer(250, e -> {
            String q = txtSearch.getText().trim();
            if (!q.isEmpty()) {
                performSearch(q, false);
            }
        });
        searchDebounceTimer.setRepeats(false);

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                searchDebounceTimer.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                if (txtSearch.getText().trim().isEmpty()) {
                    searchDebounceTimer.stop();
                } else {
                    searchDebounceTimer.restart();
                }
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                searchDebounceTimer.restart();
            }
        });

        txtSearch.addActionListener(e -> {
            searchDebounceTimer.stop();
            handleSearch();
        });
        txtSearch.registerKeyboardAction(
                e -> clearSearch(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_FOCUSED
        );

        JButton btnSearch = UiTheme.createSecondaryButton("Search", new UiTheme.VectorIcon(UiTheme.IconType.SEARCH, 13), "Search products");
        btnSearch.addActionListener(e -> {
            searchDebounceTimer.stop();
            handleSearch();
        });

        JButton btnRefresh = UiTheme.createSecondaryButton("Refresh", new UiTheme.VectorIcon(UiTheme.IconType.REFRESH, 13), "Reset search/sort view and reload live stock levels from the BST");
        btnRefresh.addActionListener(e -> handleRefresh());

        btnAddProduct = UiTheme.createPrimaryButton("Add Product", new UiTheme.VectorIcon(UiTheme.IconType.PLUS, 13), "Open modal to add a new product");
        btnAddProduct.addActionListener(e -> handleOpenAddDialog());

        btnDeleteProduct = UiTheme.createOutlineDangerButton("Delete", new UiTheme.VectorIcon(UiTheme.IconType.DELETE, 13), "Delete the selected product");
        btnDeleteProduct.setEnabled(false);
        btnDeleteProduct.addActionListener(e -> handleDeleteProduct());

        rightBox.add(btnSearch);
        rightBox.add(btnRefresh);
        rightBox.add(btnAddProduct);
        rightBox.add(btnDeleteProduct);

        toolbar.add(rightBox, BorderLayout.EAST);
        return toolbar;
    }

    private JPanel createSortBar() {
        JPanel sortBar = new JPanel(new BorderLayout(12, 0));
        sortBar.setOpaque(false);
        sortBar.setBorder(new EmptyBorder(0, 0, 2, 0));

        lblSortStatus = new JLabel();
        lblSortStatus.setFont(UiTheme.FONT_SUBTITLE);
        lblSortStatus.setOpaque(true);
        lblSortStatus.setBackground(UiTheme.SURFACE_ALT);
        lblSortStatus.setForeground(UiTheme.TEXT_PRIMARY);
        lblSortStatus.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER_CARD, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        sortBar.add(lblSortStatus, BorderLayout.CENTER);

        JPanel sortBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sortBtns.setOpaque(false);

        btnSortByCode = UiTheme.createToggleSortButton(
                "By Code",
                null,
                true,
                "Default BST in-order sequence sorted ascending by Product Code"
        );
        btnSortStockAsc = UiTheme.createToggleSortButton(
                "Stock: Low to High",
                null,
                false,
                "Sort ascending by In Stock quantity (fewest & out-of-stock first)"
        );
        btnSortStockDesc = UiTheme.createToggleSortButton(
                "Stock: High to Low",
                null,
                false,
                "Sort descending by In Stock quantity (highest stock first)"
        );

        btnSortByCode.addActionListener(e -> applySortMode(CatalogTableModel.SORT_BY_SKU_ASC, true));
        btnSortStockAsc.addActionListener(e -> applySortMode(CatalogTableModel.SORT_BY_STOCK_ASC, true));
        btnSortStockDesc.addActionListener(e -> applySortMode(CatalogTableModel.SORT_BY_STOCK_DESC, true));

        sortBtns.add(btnSortByCode);
        sortBtns.add(btnSortStockAsc);
        sortBtns.add(btnSortStockDesc);

        sortBar.add(sortBtns, BorderLayout.EAST);
        return sortBar;
    }

    private JLabel createPill(Color bg, Color border, Color fg) {
        JLabel lbl = new JLabel();
        lbl.setFont(UiTheme.FONT_BADGE);
        lbl.setOpaque(true);
        lbl.setBackground(bg);
        lbl.setForeground(fg);
        lbl.setBorder(new CompoundBorder(
                new LineBorder(border, 1, true),
                new EmptyBorder(4, 10, 4, 10)
        ));
        return lbl;
    }

    private JScrollPane createTable() {
        tblCatalog = new JTable(catalogTableModel);
        UiTheme.configureTable(tblCatalog);
        tblCatalog.setDefaultRenderer(Object.class, UiTheme.createCatalogCellRenderer());
        tblCatalog.setFillsViewportHeight(true);

        TableColumnModel colModel = tblCatalog.getColumnModel();
        colModel.getColumn(0).setPreferredWidth(95);
        colModel.getColumn(1).setPreferredWidth(280);
        colModel.getColumn(2).setPreferredWidth(120);
        colModel.getColumn(3).setPreferredWidth(100);
        colModel.getColumn(4).setPreferredWidth(120);

        colModel.getColumn(4).setCellRenderer(new UiTheme.StatusPillRenderer());

        tblCatalog.getTableHeader().setToolTipText("Click Product Code or In Stock header to sort");
        tblCatalog.getTableHeader().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int col = tblCatalog.columnAtPoint(e.getPoint());
                if (col == 3 || col == 4) {
                    int next = (catalogTableModel.getSortMode() == CatalogTableModel.SORT_BY_STOCK_ASC)
                            ? CatalogTableModel.SORT_BY_STOCK_DESC
                            : CatalogTableModel.SORT_BY_STOCK_ASC;
                    applySortMode(next, true);
                } else if (col == 0) {
                    applySortMode(CatalogTableModel.SORT_BY_SKU_ASC, true);
                }
            }
        });

        tblCatalog.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tblCatalog.getSelectedRow();
                if (row >= 0) {
                    Product p = catalogTableModel.getProductAt(row);
                    if (p != null) {
                        selectProduct(p);
                    }
                }
            }
        });

        JScrollPane sp = UiTheme.createModernScrollPane(tblCatalog);
        sp.setBorder(new LineBorder(UiTheme.BORDER_CARD, 1));
        return sp;
    }

    private JPanel createTableFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(6, 4, 2, 4));

        lblTableSummary = new JLabel("Showing all products in catalog");
        lblTableSummary.setFont(UiTheme.FONT_HINT);
        lblTableSummary.setForeground(UiTheme.TEXT_MUTED);

        JLabel lblSortHint = new JLabel("Click 'In Stock' header or buttons above to sort by stock");
        lblSortHint.setFont(UiTheme.FONT_HINT);
        lblSortHint.setForeground(UiTheme.TEXT_MUTED);

        footer.add(lblTableSummary, BorderLayout.WEST);
        footer.add(lblSortHint, BorderLayout.EAST);
        return footer;
    }

    public void applySortMode(int mode, boolean notifyFeedback) {
        catalogTableModel.setSortMode(mode);
        if (selectedProduct != null) {
            int row = catalogTableModel.findRowBySkuId(selectedProduct.getSkuId());
            if (row >= 0 && row < tblCatalog.getRowCount()) {
                tblCatalog.setRowSelectionInterval(row, row);
                tblCatalog.scrollRectToVisible(tblCatalog.getCellRect(row, 0, true));
            }
        } else if (tblCatalog.getRowCount() > 0) {
            tblCatalog.scrollRectToVisible(tblCatalog.getCellRect(0, 0, true));
        }
        updateSortUi();
        if (notifyFeedback) {
            if (mode == CatalogTableModel.SORT_BY_STOCK_ASC) {
                mainFrame.setFeedback(true, "Products sorted by In Stock (fewest first).");
            } else if (mode == CatalogTableModel.SORT_BY_STOCK_DESC) {
                mainFrame.setFeedback(true, "Products sorted by In Stock (highest first).");
            } else {
                mainFrame.setFeedback(true, "Products sorted by Product Code (default BST order).");
            }
        }
    }

    private void updateSortUi() {
        int mode = catalogTableModel.getSortMode();
        UiTheme.setToggleSortActive(btnSortByCode, mode == CatalogTableModel.SORT_BY_SKU_ASC);
        UiTheme.setToggleSortActive(btnSortStockAsc, mode == CatalogTableModel.SORT_BY_STOCK_ASC);
        UiTheme.setToggleSortActive(btnSortStockDesc, mode == CatalogTableModel.SORT_BY_STOCK_DESC);

        if (lblSortStatus != null) {
            String desc;
            String tech = "";
            if (mode == CatalogTableModel.SORT_BY_STOCK_ASC) {
                desc = "In Stock — Fewest First (Ascending)";
                if (technicalDetails) {
                    tech = " · Stable InsertionSort";
                }
            } else if (mode == CatalogTableModel.SORT_BY_STOCK_DESC) {
                desc = "In Stock — Most First (Descending)";
                if (technicalDetails) {
                    tech = " · Stable InsertionSort";
                }
            } else {
                desc = "Product Code (Ascending)";
                if (technicalDetails) {
                    tech = " · BST In-Order";
                }
            }
            lblSortStatus.setText(" Showing: " + desc + tech);
        }

        if (tblCatalog != null) {
            TableColumnModel cols = tblCatalog.getColumnModel();
            if (cols.getColumnCount() >= 5) {
                cols.getColumn(0).setHeaderValue(mode == CatalogTableModel.SORT_BY_SKU_ASC ? "Product Code ↑" : "Product Code");
                if (mode == CatalogTableModel.SORT_BY_STOCK_ASC) {
                    cols.getColumn(3).setHeaderValue("In Stock ↑");
                } else if (mode == CatalogTableModel.SORT_BY_STOCK_DESC) {
                    cols.getColumn(3).setHeaderValue("In Stock ↓");
                } else {
                    cols.getColumn(3).setHeaderValue("In Stock");
                }
                tblCatalog.getTableHeader().repaint();
            }
        }
    }

    private void handleOpenAddDialog() {
        Frame topFrame = (Frame) SwingUtilities.getWindowAncestor(this);
        AddProductDialog dialog = new AddProductDialog(topFrame, service, mainFrame);
        dialog.setVisible(true);

        if (dialog.isProductAdded()) {
            refreshTables();
        }
    }

    private void selectProduct(Product p) {
        this.selectedProduct = p;
        updateDeleteButtonState();
        int row = catalogTableModel.findRowBySkuId(p.getSkuId());
        int avail = row >= 0 ? catalogTableModel.getAvailableStockAt(row) : service.getAvailableStock(p.getSkuId());
        int reserved = row >= 0 ? catalogTableModel.getReservedStockAt(row) : service.getReservedQtyInQueue(p.getSkuId());
        String stockNote = reserved > 0
                ? avail + " available (" + reserved + " queued to ship)"
                : avail + " units in stock";
        lblTableSummary.setText("Selected: Code #" + p.getSkuId() + " (" + p.getName() + ") • ₱"
                + String.format("%,.2f", p.getPrice()) + " • " + stockNote + ".");
    }

    private void updateDeleteButtonState() {
        btnDeleteProduct.setEnabled(selectedProduct != null);
    }

    @Override
    public void removeNotify() {
        if (searchDebounceTimer != null) {
            searchDebounceTimer.stop();
        }
        super.removeNotify();
    }

    private void handleSearch() {
        String query = txtSearch.getText().trim();
        if (query.isEmpty()) {
            mainFrame.setFeedback(false, "Please type a product code or product name to search.");
            return;
        }
        performSearch(query, true);
    }

    private void performSearch(String query, boolean explicitAction) {
        int matchedRow = -1;
        Product product = null;

        try {
            int skuId = Integer.parseInt(query);
            product = service.findProduct(skuId);
            if (product != null) {
                matchedRow = catalogTableModel.findRowBySkuId(skuId);
            }
        } catch (NumberFormatException ignored) {
        }

        if (product == null) {
            matchedRow = catalogTableModel.findRowByNameQuery(query.toLowerCase());
            if (matchedRow >= 0) {
                product = catalogTableModel.getProductAt(matchedRow);
            }
        }

        if (product != null) {
            selectProduct(product);
            mainFrame.setFeedback(true, "Found " + product.getName() + " (Code #" + product.getSkuId() + ").");
            if (matchedRow >= 0 && matchedRow < tblCatalog.getRowCount()) {
                tblCatalog.setRowSelectionInterval(matchedRow, matchedRow);
                tblCatalog.scrollRectToVisible(tblCatalog.getCellRect(matchedRow, 0, true));
            }
        } else if (explicitAction) {
            selectedProduct = null;
            updateDeleteButtonState();
            mainFrame.setFeedback(false, "No product found matching '" + query + "'.");
            lblTableSummary.setText("No product found matching '" + query + "'.");
        }
    }

    private void clearSearch() {
        clearSelectionState();
        mainFrame.setFeedback(true, "Search cleared.");
        updateFilterPills();
    }

    public void clearSelectionState() {
        if (searchDebounceTimer != null) {
            searchDebounceTimer.stop();
        }
        txtSearch.setText("");
        selectedProduct = null;
        updateDeleteButtonState();
        tblCatalog.clearSelection();
    }

    private void handleDeleteProduct() {
        if (selectedProduct == null) {
            mainFrame.setFeedback(false, "Please select a product row first.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete " + selectedProduct.getName() + " (Code #" + selectedProduct.getSkuId() + ")?",
                "Confirm Delete Product", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            int skuId = selectedProduct.getSkuId();
            String name = selectedProduct.getName();
            OpResult result = service.deleteProduct(skuId);
            if (result.isSuccess()) {
                selectedProduct = null;
                updateDeleteButtonState();
                mainFrame.setFeedback(true, "Product '" + name + "' was deleted.");
                mainFrame.refreshAll();
            } else {
                mainFrame.setFeedback(false, result.getMessage());
                JOptionPane.showMessageDialog(this, result.getMessage(), "Delete Blocked", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void updateFilterPills() {
        int total = catalogTableModel.getTotalCount();
        int healthy = catalogTableModel.getHealthyCount();
        int attention = catalogTableModel.getAttentionCount();

        if (lblPillAll != null) {
            lblPillAll.setText("All (" + total + ")");
        }
        if (lblPillHealthy != null) {
            lblPillHealthy.setText("In Stock (" + healthy + ")");
        }
        if (lblPillAttention != null) {
            lblPillAttention.setText("Low / Out (" + attention + ")");
        }
        if (lblTableSummary != null && selectedProduct == null) {
            lblTableSummary.setText("Showing all " + total + " products in catalog");
        }
    }

    private void handleRefresh() {
        clearSelectionState();
        if (catalogTableModel.getSortMode() != CatalogTableModel.SORT_BY_SKU_ASC) {
            catalogTableModel.setSortMode(CatalogTableModel.SORT_BY_SKU_ASC);
        }
        mainFrame.refreshAll();
        if (tblCatalog != null && tblCatalog.getRowCount() > 0) {
            tblCatalog.scrollRectToVisible(tblCatalog.getCellRect(0, 0, true));
        }
        mainFrame.setFeedback(true, "Product catalog refreshed from BST.");
    }

    public void refreshTables() {
        catalogTableModel.refresh();
        if (selectedProduct != null) {
            Product updated = service.findProduct(selectedProduct.getSkuId());
            if (updated != null) {
                selectProduct(updated);
                int row = catalogTableModel.findRowBySkuId(updated.getSkuId());
                if (row >= 0 && row < tblCatalog.getRowCount()) {
                    tblCatalog.setRowSelectionInterval(row, row);
                }
            } else {
                selectedProduct = null;
                updateDeleteButtonState();
            }
        }
        updateFilterPills();
        updateSortUi();
        if (lblTreeHeightBadge != null && technicalDetails) {
            lblTreeHeightBadge.setText(" BST Height: " + service.getInventoryBst().height() + " | Size: " + service.getInventoryBst().size() + " ");
        }
    }
}
