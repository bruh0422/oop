package ui;

import exception.BookingException;
import exception.SeatUnavailableException;
import model.Booking;
import model.CinemaHall;
import model.Customer;
import model.Movie;
import model.Seat;
import model.Show;
import payment.CashPayment;
import payment.CreditCardPayment;
import payment.MobilePayment;
import payment.PaymentMethod;
import service.CinemaHallService;
import service.CinemaSystem;
import service.DataStorage;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Reusable Swing panel representing a single cinema branch with 3 functional tabs:
 * Available Shows & Booking, My Bookings & Cancellation, and Back-End Maintenance.
 */
public final class CinemaBranchPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final Color COLOR_REGULAR_AVAILABLE = new Color(144, 238, 144);
    private static final Color COLOR_VIP_AVAILABLE = new Color(255, 215, 0);
    private static final Color COLOR_SELECTED = new Color(135, 206, 250);
    private static final Color COLOR_BOOKED = new Color(211, 211, 211);

    private final String branchName;
    private transient CinemaHallService service;
    private final String dataFilePath;

    // Tab 1: Available Shows & Booking
    private JTextField searchField;
    private DefaultTableModel showsTableModel;
    private JTable showsTable;
    private JTextField customerNameField;
    private JCheckBox vipCheckBox;
    private JComboBox<String> paymentMethodCombo;
    private JLabel paymentDetailLabel;
    private JTextField paymentDetailField;
    private JPanel seatMapContainer;
    private JLabel seatMapHeaderLabel;
    private JLabel selectedSeatsLabel;
    private JLabel totalPriceLabel;
    private final transient Set<String> selectedSeatCodes = new LinkedHashSet<>();
    private String currentSearchKeyword = "";

    // Tab 2: My Bookings & Cancellation
    private DefaultTableModel bookingsTableModel;
    private JTable bookingsTable;
    private JTextField cancelReasonField;

    // Tab 3: Back-End Maintenance (Admin)
    private JTextField movieTitleField;
    private JTextField movieGenreField;
    private JTextField movieDurationField;
    private JTextField movieBasePriceField;
    private JTextField hallNameField;
    private JTextField hallRowsField;
    private JTextField hallColsField;
    private JComboBox<MovieItem> movieComboBox;
    private JComboBox<HallItem> hallComboBox;
    private JTextField showTimeField;
    private DefaultTableModel adminShowsTableModel;
    private JTable adminShowsTable;
    private JLabel summaryLabel;

    public CinemaBranchPanel(String branchName, CinemaHallService service, String dataFilePath) {
        if (branchName == null || branchName.isBlank()) {
            throw new IllegalArgumentException("Branch name must not be null or blank.");
        }
        if (service == null) {
            throw new IllegalArgumentException("Service must not be null.");
        }
        this.branchName = branchName.trim();
        this.service = service;
        this.dataFilePath = (dataFilePath == null || dataFilePath.isBlank())
                ? CinemaSystem.DEFAULT_DATA_FILE
                : dataFilePath;

        setLayout(new BorderLayout());
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Available Shows & Booking", createBookingTab());
        tabbedPane.addTab("My Bookings & Cancellation", createBookingsTab());
        tabbedPane.addTab("Back-End Maintenance (Admin)", createAdminTab());

        add(tabbedPane, BorderLayout.CENTER);
        refreshAllTabs();
    }

    public String getBranchName() {
        return branchName;
    }

    public String getDataFilePath() {
        return dataFilePath;
    }

    private JPanel createBookingTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Top search bar
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        searchPanel.add(new JLabel("Search Movie:"));
        searchField = new JTextField(24);
        JButton searchButton = new JButton("Search");
        JButton resetButton = new JButton("Reset");

        searchButton.addActionListener(e -> {
            currentSearchKeyword = searchField.getText().trim();
            refreshShowsTable();
        });
        resetButton.addActionListener(e -> {
            searchField.setText("");
            currentSearchKeyword = "";
            refreshShowsTable();
        });

        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(resetButton);
        panel.add(searchPanel, BorderLayout.NORTH);

        // Shows table
        showsTableModel = createReadOnlyModel(
                new String[]{"Show ID", "Movie", "Hall", "Show Time", "Base Price", "Available"}
        );
        showsTable = new JTable(showsTableModel);
        showsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        showsTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectedSeatCodes.clear();
                renderSeatMapForSelectedShow();
                updateLivePricePreview();
            }
        });
        JScrollPane showsScrollPane = new JScrollPane(showsTable);
        showsScrollPane.setPreferredSize(new Dimension(1000, 180));

        // Bottom booking & seat map panel
        JPanel lowerPanel = new JPanel(new BorderLayout(8, 8));

        // Customer details + legend
        JPanel customerAndLegendPanel = new JPanel(new BorderLayout(8, 4));
        JPanel customerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        customerPanel.setBorder(BorderFactory.createTitledBorder("Customer Details"));
        customerPanel.add(new JLabel("Customer Name:"));
        customerNameField = new JTextField(18);
        vipCheckBox = new JCheckBox("VIP Member (10% Off)");
        vipCheckBox.addActionListener(e -> updateLivePricePreview());
        customerPanel.add(customerNameField);
        customerPanel.add(vipCheckBox);

        JPanel legendPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        legendPanel.setBorder(BorderFactory.createTitledBorder("Seat Legend"));
        legendPanel.add(createLegendBadge("Regular", COLOR_REGULAR_AVAILABLE));
        legendPanel.add(createLegendBadge("VIP (1.5x)", COLOR_VIP_AVAILABLE));
        legendPanel.add(createLegendBadge("Selected", COLOR_SELECTED));
        legendPanel.add(createLegendBadge("Booked", COLOR_BOOKED));

        customerAndLegendPanel.add(customerPanel, BorderLayout.WEST);
        customerAndLegendPanel.add(legendPanel, BorderLayout.CENTER);
        lowerPanel.add(customerAndLegendPanel, BorderLayout.NORTH);

        // Interactive Seat Map
        JPanel seatMapWrapper = new JPanel(new BorderLayout(6, 6));
        seatMapWrapper.setBorder(BorderFactory.createTitledBorder("Interactive Seat Map"));
        seatMapHeaderLabel = new JLabel("Select a show above to view its seat map.", SwingConstants.CENTER);
        seatMapHeaderLabel.setFont(seatMapHeaderLabel.getFont().deriveFont(Font.BOLD));
        seatMapWrapper.add(seatMapHeaderLabel, BorderLayout.NORTH);

        seatMapContainer = new JPanel(new BorderLayout());
        seatMapWrapper.add(new JScrollPane(seatMapContainer), BorderLayout.CENTER);
        lowerPanel.add(seatMapWrapper, BorderLayout.CENTER);

        // Action bar (Payment + Summary + Book button)
        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        paymentMethodCombo = new JComboBox<>(new String[]{"Cash", "Credit Card", "Mobile Pay (LINE Pay)"});
        paymentDetailLabel = new JLabel("Detail:");
        paymentDetailField = new JTextField(12);
        paymentDetailField.setEnabled(false);
        paymentMethodCombo.addActionListener(e -> updatePaymentDetailFieldState());

        selectedSeatsLabel = new JLabel("Selected Seats: None");
        totalPriceLabel = new JLabel("Total Price: $0.00");
        totalPriceLabel.setFont(totalPriceLabel.getFont().deriveFont(Font.BOLD, 14f));
        JButton bookButton = new JButton("Book Selected Seats");
        bookButton.addActionListener(e -> handleBookTickets());

        actionBar.add(new JLabel("Payment:"));
        actionBar.add(paymentMethodCombo);
        actionBar.add(paymentDetailLabel);
        actionBar.add(paymentDetailField);
        actionBar.add(Box.createHorizontalStrut(8));
        actionBar.add(selectedSeatsLabel);
        actionBar.add(Box.createHorizontalStrut(8));
        actionBar.add(totalPriceLabel);
        actionBar.add(Box.createHorizontalStrut(8));
        actionBar.add(bookButton);
        lowerPanel.add(actionBar, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, showsScrollPane, lowerPanel);
        splitPane.setResizeWeight(0.32);
        panel.add(splitPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createBookingsTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        bookingsTableModel = createReadOnlyModel(new String[]{
                "Booking ID", "Customer", "Role", "Movie", "Show Time",
                "Seats", "Total Paid", "Payment", "Status", "Refund", "Cancel Reason"
        });
        bookingsTable = new JTable(bookingsTableModel);
        bookingsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(bookingsTable), BorderLayout.CENTER);

        JPanel cancelPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        cancelPanel.setBorder(BorderFactory.createTitledBorder("Cancellation"));
        cancelPanel.add(new JLabel("Cancel Reason (Optional):"));
        cancelReasonField = new JTextField(24);
        JButton cancelBookingButton = new JButton("Cancel Selected Booking");
        cancelBookingButton.addActionListener(e -> handleCancelBooking());

        cancelPanel.add(cancelReasonField);
        cancelPanel.add(cancelBookingButton);
        panel.add(cancelPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createAdminTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Top forms panel (Add Movie + Add/Edit Hall + Schedule Show)
        JPanel formsPanel = new JPanel(new GridLayout(1, 3, 10, 0));

        // Add Movie form
        JPanel addMoviePanel = new JPanel(new GridBagLayout());
        addMoviePanel.setBorder(BorderFactory.createTitledBorder("Add Movie"));
        movieTitleField = new JTextField(12);
        movieGenreField = new JTextField(12);
        movieDurationField = new JTextField(12);
        movieBasePriceField = new JTextField(12);
        JButton addMovieButton = new JButton("Add Movie");
        addMovieButton.addActionListener(e -> handleAddMovie());

        addFormRow(addMoviePanel, 0, "Title:", movieTitleField);
        addFormRow(addMoviePanel, 1, "Genre:", movieGenreField);
        addFormRow(addMoviePanel, 2, "Duration (min):", movieDurationField);
        addFormRow(addMoviePanel, 3, "Base Price ($):", movieBasePriceField);
        GridBagConstraints btnGbc = new GridBagConstraints();
        btnGbc.gridx = 1;
        btnGbc.gridy = 4;
        btnGbc.anchor = GridBagConstraints.EAST;
        btnGbc.insets = new Insets(6, 4, 4, 4);
        addMoviePanel.add(addMovieButton, btnGbc);

        // Add / Edit Hall form
        JPanel hallManagePanel = new JPanel(new GridBagLayout());
        hallManagePanel.setBorder(BorderFactory.createTitledBorder("Add / Edit Hall"));
        hallNameField = new JTextField(12);
        hallRowsField = new JTextField(12);
        hallColsField = new JTextField(12);
        JButton addHallButton = new JButton("Add Hall");
        addHallButton.addActionListener(e -> handleAddHall());
        JButton editHallButton = new JButton("Edit Hall...");
        editHallButton.addActionListener(e -> handleEditHall());

        addFormRow(hallManagePanel, 0, "Hall Name:", hallNameField);
        addFormRow(hallManagePanel, 1, "Rows (1-26):", hallRowsField);
        addFormRow(hallManagePanel, 2, "Columns:", hallColsField);
        JPanel hallBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        hallBtnPanel.add(editHallButton);
        hallBtnPanel.add(addHallButton);
        GridBagConstraints hallBtnGbc = new GridBagConstraints();
        hallBtnGbc.gridx = 0;
        hallBtnGbc.gridy = 3;
        hallBtnGbc.gridwidth = 2;
        hallBtnGbc.anchor = GridBagConstraints.EAST;
        hallBtnGbc.insets = new Insets(6, 4, 4, 4);
        hallManagePanel.add(hallBtnPanel, hallBtnGbc);

        // Schedule New Show form
        JPanel addShowPanel = new JPanel(new GridBagLayout());
        addShowPanel.setBorder(BorderFactory.createTitledBorder("Schedule New Show"));
        movieComboBox = new JComboBox<>();
        hallComboBox = new JComboBox<>();
        showTimeField = new JTextField(12);
        JButton addShowButton = new JButton("Add Show");
        addShowButton.addActionListener(e -> handleAddShow());

        addFormRow(addShowPanel, 0, "Movie:", movieComboBox);
        addFormRow(addShowPanel, 1, "Hall:", hallComboBox);
        addFormRow(addShowPanel, 2, "Show Time:", showTimeField);
        GridBagConstraints showBtnGbc = new GridBagConstraints();
        showBtnGbc.gridx = 1;
        showBtnGbc.gridy = 3;
        showBtnGbc.anchor = GridBagConstraints.EAST;
        showBtnGbc.insets = new Insets(6, 4, 4, 4);
        addShowPanel.add(addShowButton, showBtnGbc);

        formsPanel.add(addMoviePanel);
        formsPanel.add(hallManagePanel);
        formsPanel.add(addShowPanel);
        panel.add(formsPanel, BorderLayout.NORTH);

        // Center: Shows table + Edit/Remove buttons
        JPanel showsManagePanel = new JPanel(new BorderLayout(6, 6));
        showsManagePanel.setBorder(BorderFactory.createTitledBorder("Scheduled Shows"));
        adminShowsTableModel = createReadOnlyModel(
                new String[]{"Show ID", "Movie", "Hall", "Show Time", "Base Price", "Available / Total"}
        );
        adminShowsTable = new JTable(adminShowsTableModel);
        adminShowsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        showsManagePanel.add(new JScrollPane(adminShowsTable), BorderLayout.CENTER);

        JPanel showActionsBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton editShowButton = new JButton("Edit Selected Show");
        editShowButton.addActionListener(e -> handleEditShow());
        JButton removeShowButton = new JButton("Remove Selected Show");
        removeShowButton.addActionListener(e -> handleRemoveShow());
        showActionsBar.add(editShowButton);
        showActionsBar.add(removeShowButton);
        showsManagePanel.add(showActionsBar, BorderLayout.SOUTH);
        panel.add(showsManagePanel, BorderLayout.CENTER);

        // Bottom: Persistence & Summary bar
        JPanel bottomBar = new JPanel(new BorderLayout(10, 6));
        bottomBar.setBorder(BorderFactory.createTitledBorder("Persistence & Summary (" + branchName + ")"));

        JPanel persistenceButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton saveButton = new JButton("Save Data (Serialize)");
        JButton reloadButton = new JButton("Reload Data");
        saveButton.addActionListener(e -> handleSaveData());
        reloadButton.addActionListener(e -> handleReloadData());
        persistenceButtons.add(saveButton);
        persistenceButtons.add(reloadButton);

        summaryLabel = new JLabel("Movies: 0 | Halls: 0 | Shows: 0 | Active Bookings: 0 | Total Revenue: $0.00");
        summaryLabel.setFont(summaryLabel.getFont().deriveFont(Font.BOLD));
        JPanel summaryPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        summaryPanel.add(summaryLabel);

        bottomBar.add(persistenceButtons, BorderLayout.WEST);
        bottomBar.add(summaryPanel, BorderLayout.CENTER);
        panel.add(bottomBar, BorderLayout.SOUTH);

        return panel;
    }

    private void handleBookTickets() {
        String showId = getSelectedShowId(showsTable, showsTableModel);
        if (showId == null) {
            showInfo("Please select a show first.");
            return;
        }
        String customerName = customerNameField.getText().trim();
        if (customerName.isEmpty()) {
            showError("Please enter a customer name.");
            return;
        }
        if (selectedSeatCodes.isEmpty()) {
            showInfo("Please select at least one seat on the seat map.");
            return;
        }

        try {
            String userId = "CUST-" + System.currentTimeMillis();
            Customer customer = new Customer(userId, customerName, vipCheckBox.isSelected());
            PaymentMethod paymentMethod = createSelectedPaymentMethod();
            List<String> seats = new ArrayList<>(selectedSeatCodes);
            Booking booking = service.bookTickets(customer, showId, seats, paymentMethod);

            showInfo(String.format(
                    "[%s] Booking confirmed!\nBooking ID: %s\nSeats: %s\nTotal Paid: $%.2f\n%s",
                    branchName,
                    booking.getBookingId(),
                    booking.getSeatCodesSummary(),
                    booking.getTotalPrice(),
                    booking.getPaymentReceipt()
            ));
            selectedSeatCodes.clear();
            paymentDetailField.setText("");
            refreshAllTabs();
        } catch (BookingException | SeatUnavailableException | IllegalArgumentException ex) {
            showError(ex.getMessage());
            renderSeatMapForSelectedShow();
            updateLivePricePreview();
        }
    }

    private void updatePaymentDetailFieldState() {
        String selected = String.valueOf(paymentMethodCombo.getSelectedItem());
        if ("Credit Card".equals(selected)) {
            paymentDetailLabel.setText("Card #:");
            paymentDetailField.setEnabled(true);
        } else if ("Mobile Pay (LINE Pay)".equals(selected)) {
            paymentDetailLabel.setText("Account:");
            paymentDetailField.setEnabled(true);
        } else {
            paymentDetailLabel.setText("Detail:");
            paymentDetailField.setText("");
            paymentDetailField.setEnabled(false);
        }
    }

    private PaymentMethod createSelectedPaymentMethod() {
        String selected = String.valueOf(paymentMethodCombo.getSelectedItem());
        String detail = paymentDetailField.getText().trim();
        if ("Credit Card".equals(selected)) {
            return new CreditCardPayment(detail);
        }
        if ("Mobile Pay (LINE Pay)".equals(selected)) {
            return new MobilePayment("LINE Pay", detail);
        }
        return new CashPayment();
    }

    private void handleCancelBooking() {
        int selectedRow = bookingsTable.getSelectedRow();
        if (selectedRow < 0) {
            showInfo("Please select a booking to cancel.");
            return;
        }
        String bookingId = String.valueOf(bookingsTableModel.getValueAt(selectedRow, 0));
        String reason = cancelReasonField.getText().trim();

        try {
            double refund = service.cancelBooking(bookingId, reason);
            String refundMsg = String.format("[%s] Booking %s cancelled.\nRefund Amount: $%.2f",
                    branchName, bookingId, refund);
            for (Booking b : service.getAllBookings()) {
                if (b.getBookingId().equals(bookingId) && b.getRefundReceipt() != null) {
                    refundMsg += "\n" + b.getRefundReceipt();
                    break;
                }
            }
            showInfo(refundMsg);
            cancelReasonField.setText("");
            refreshAllTabs();
        } catch (BookingException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleAddMovie() {
        try {
            String title = movieTitleField.getText().trim();
            String genre = movieGenreField.getText().trim();
            int duration = Integer.parseInt(movieDurationField.getText().trim());
            double basePrice = Double.parseDouble(movieBasePriceField.getText().trim());

            Movie movie = service.addMovie(title, genre, duration, basePrice);
            showInfo("Movie added: " + movie.getTitle() + " (" + movie.getMovieId() + ")");
            movieTitleField.setText("");
            movieGenreField.setText("");
            movieDurationField.setText("");
            movieBasePriceField.setText("");
            refreshAllTabs();
        } catch (NumberFormatException ex) {
            showError("Duration must be a valid integer and Base Price must be a valid number.");
        } catch (BookingException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleAddHall() {
        try {
            String name = hallNameField.getText().trim();
            int rows = Integer.parseInt(hallRowsField.getText().trim());
            int cols = Integer.parseInt(hallColsField.getText().trim());

            CinemaHall hall = service.addHall(name, rows, cols);
            showInfo("Hall added: " + hall.getName() + " (" + hall.getHallId() + ", "
                    + hall.getRows() + "x" + hall.getCols() + ")");
            hallNameField.setText("");
            hallRowsField.setText("");
            hallColsField.setText("");
            refreshAllTabs();
        } catch (NumberFormatException ex) {
            showError("Rows and Columns must be valid integers.");
        } catch (BookingException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleEditHall() {
        List<CinemaHall> halls = service.getHalls();
        if (halls.isEmpty()) {
            showInfo("No cinema halls available to edit.");
            return;
        }

        JComboBox<HallItem> editHallCombo = new JComboBox<>();
        for (CinemaHall hall : halls) {
            editHallCombo.addItem(new HallItem(hall));
        }
        CinemaHall initial = ((HallItem) editHallCombo.getSelectedItem()).hall;
        JTextField editNameField = new JTextField(initial.getName(), 16);
        JTextField editRowsField = new JTextField(String.valueOf(initial.getRows()), 16);
        JTextField editColsField = new JTextField(String.valueOf(initial.getCols()), 16);

        editHallCombo.addActionListener(e -> {
            HallItem item = (HallItem) editHallCombo.getSelectedItem();
            if (item != null) {
                editNameField.setText(item.hall.getName());
                editRowsField.setText(String.valueOf(item.hall.getRows()));
                editColsField.setText(String.valueOf(item.hall.getCols()));
            }
        });

        JPanel editPanel = new JPanel(new GridBagLayout());
        addFormRow(editPanel, 0, "Select Hall:", editHallCombo);
        addFormRow(editPanel, 1, "Hall Name:", editNameField);
        addFormRow(editPanel, 2, "Rows (1-26):", editRowsField);
        addFormRow(editPanel, 3, "Columns:", editColsField);

        int result = JOptionPane.showConfirmDialog(
                this,
                editPanel,
                "Edit Cinema Hall (" + branchName + ")",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        HallItem selected = (HallItem) editHallCombo.getSelectedItem();
        if (selected == null) {
            return;
        }
        try {
            String newName = editNameField.getText().trim();
            int newRows = Integer.parseInt(editRowsField.getText().trim());
            int newCols = Integer.parseInt(editColsField.getText().trim());

            CinemaHall updated = service.updateHall(selected.hall.getHallId(), newName, newRows, newCols);
            selectedSeatCodes.clear();
            refreshAllTabs();
            showInfo("Hall " + updated.getHallId() + " updated: " + updated);
        } catch (NumberFormatException ex) {
            showError("Rows and Columns must be valid integers.");
        } catch (BookingException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleAddShow() {
        MovieItem movieItem = (MovieItem) movieComboBox.getSelectedItem();
        HallItem hallItem = (HallItem) hallComboBox.getSelectedItem();
        if (movieItem == null || hallItem == null) {
            showError("Please ensure both a movie and a hall are available and selected.");
            return;
        }
        String showTime = showTimeField.getText().trim();

        try {
            Show show = service.addShow(movieItem.movie.getMovieId(), hallItem.hall.getHallId(), showTime);
            showInfo("Show scheduled: " + show.getShowId() + " (" + show.getShowTime() + ")");
            showTimeField.setText("");
            refreshAllTabs();
        } catch (BookingException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleEditShow() {
        String showId = getSelectedShowId(adminShowsTable, adminShowsTableModel);
        if (showId == null) {
            showInfo("Please select a show to edit.");
            return;
        }
        Show show = findShowById(showId);
        if (show == null) {
            showError("Selected show could not be found.");
            return;
        }

        JComboBox<MovieItem> editMovieCombo = new JComboBox<>();
        for (Movie movie : service.getMovies()) {
            MovieItem item = new MovieItem(movie);
            editMovieCombo.addItem(item);
            if (movie.getMovieId().equals(show.getMovie().getMovieId())) {
                editMovieCombo.setSelectedItem(item);
            }
        }

        JComboBox<HallItem> editHallCombo = new JComboBox<>();
        for (CinemaHall hall : service.getHalls()) {
            HallItem item = new HallItem(hall);
            editHallCombo.addItem(item);
            if (hall.getHallId().equals(show.getHall().getHallId())) {
                editHallCombo.setSelectedItem(item);
            }
        }

        JTextField editShowTimeField = new JTextField(show.getShowTime(), 18);

        JPanel editPanel = new JPanel(new GridBagLayout());
        addFormRow(editPanel, 0, "Movie:", editMovieCombo);
        addFormRow(editPanel, 1, "Hall:", editHallCombo);
        addFormRow(editPanel, 2, "Show Time:", editShowTimeField);

        int result = JOptionPane.showConfirmDialog(
                this,
                editPanel,
                "Edit Scheduled Show (" + showId + ")",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        MovieItem selectedMovie = (MovieItem) editMovieCombo.getSelectedItem();
        HallItem selectedHall = (HallItem) editHallCombo.getSelectedItem();
        if (selectedMovie == null || selectedHall == null) {
            showError("Please select both a movie and a hall.");
            return;
        }

        try {
            service.updateShow(
                    showId,
                    selectedMovie.movie.getMovieId(),
                    selectedHall.hall.getHallId(),
                    editShowTimeField.getText().trim()
            );
            selectedSeatCodes.clear();
            refreshAllTabs();
            showInfo("Show " + showId + " updated.");
        } catch (BookingException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleRemoveShow() {
        String showId = getSelectedShowId(adminShowsTable, adminShowsTableModel);
        if (showId == null) {
            showInfo("Please select a show to remove.");
            return;
        }

        try {
            service.removeShow(showId);
            showInfo("Show " + showId + " removed.");
            selectedSeatCodes.clear();
            refreshAllTabs();
        } catch (BookingException | IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    private void handleSaveData() {
        if (!(service instanceof CinemaSystem)) {
            showError("Current service does not support file serialization.");
            return;
        }
        try {
            DataStorage.save((CinemaSystem) service, dataFilePath);
            showInfo(branchName + " data saved successfully to " + dataFilePath);
        } catch (IOException ex) {
            showError("Failed to save data: " + ex.getMessage());
        }
    }

    private void handleReloadData() {
        try {
            CinemaSystem loaded = DataStorage.load(dataFilePath);
            this.service = loaded;
            selectedSeatCodes.clear();
            currentSearchKeyword = "";
            searchField.setText("");
            refreshAllTabs();
            showInfo(branchName + " data reloaded successfully from " + dataFilePath);
        } catch (IOException | ClassNotFoundException ex) {
            showError("Failed to reload data: " + ex.getMessage());
        }
    }

    private void refreshAllTabs() {
        refreshShowsTable();
        refreshBookingsTable();
        refreshAdminTab();
        renderSeatMapForSelectedShow();
        updateLivePricePreview();
    }

    private void refreshShowsTable() {
        String previousSelection = getSelectedShowId(showsTable, showsTableModel);
        showsTableModel.setRowCount(0);
        List<Show> shows = currentSearchKeyword.isEmpty()
                ? service.getAvailableShows()
                : service.searchShows(currentSearchKeyword);

        int rowToSelect = -1;
        for (int i = 0; i < shows.size(); i++) {
            Show show = shows.get(i);
            showsTableModel.addRow(new Object[]{
                    show.getShowId(),
                    show.getMovie().getTitle(),
                    show.getHall().getName(),
                    show.getShowTime(),
                    String.format("$%.2f", show.getMovie().getBasePrice()),
                    show.getAvailableSeatCount() + " / " + show.getTotalSeatCount()
            });
            if (show.getShowId().equals(previousSelection)) {
                rowToSelect = i;
            }
        }
        if (rowToSelect >= 0) {
            showsTable.setRowSelectionInterval(rowToSelect, rowToSelect);
        } else if (showsTableModel.getRowCount() > 0) {
            showsTable.setRowSelectionInterval(0, 0);
        }
    }

    private void refreshBookingsTable() {
        bookingsTableModel.setRowCount(0);
        for (Booking booking : service.getAllBookings()) {
            Customer customer = booking.getCustomer();
            Show show = booking.getShow();
            String status = booking.isCancelled() ? "Cancelled" : "Confirmed";
            String refund = booking.isCancelled() ? String.format("$%.2f", booking.getRefundAmount()) : "-";
            String reason = booking.getCancelReason() != null && !booking.getCancelReason().isEmpty()
                    ? booking.getCancelReason()
                    : "-";
            bookingsTableModel.addRow(new Object[]{
                    booking.getBookingId(),
                    customer.getName(),
                    customer.getRole(),
                    show.getMovie().getTitle(),
                    show.getShowTime(),
                    booking.getSeatCodesSummary(),
                    String.format("$%.2f", booking.getTotalPrice()),
                    booking.getPaymentMethod().getMethodName(),
                    status,
                    refund,
                    reason
            });
        }
    }

    private void refreshAdminTab() {
        movieComboBox.removeAllItems();
        for (Movie movie : service.getMovies()) {
            movieComboBox.addItem(new MovieItem(movie));
        }

        hallComboBox.removeAllItems();
        for (CinemaHall hall : service.getHalls()) {
            hallComboBox.addItem(new HallItem(hall));
        }

        adminShowsTableModel.setRowCount(0);
        List<Show> allShows = service.getAvailableShows();
        for (Show show : allShows) {
            adminShowsTableModel.addRow(new Object[]{
                    show.getShowId(),
                    show.getMovie().getTitle(),
                    show.getHall().getName(),
                    show.getShowTime(),
                    String.format("$%.2f", show.getMovie().getBasePrice()),
                    show.getAvailableSeatCount() + " / " + show.getTotalSeatCount()
            });
        }

        int activeBookings = 0;
        for (Booking b : service.getAllBookings()) {
            if (!b.isCancelled()) {
                activeBookings++;
            }
        }
        summaryLabel.setText(String.format(
                "Movies: %d | Halls: %d | Shows: %d | Active Bookings: %d | Total Revenue: $%.2f",
                service.getMovies().size(),
                service.getHalls().size(),
                allShows.size(),
                activeBookings,
                service.getTotalRevenue()
        ));
    }

    private void renderSeatMapForSelectedShow() {
        seatMapContainer.removeAll();
        String showId = getSelectedShowId(showsTable, showsTableModel);
        Show selectedShow = findShowById(showId);

        if (selectedShow == null) {
            seatMapHeaderLabel.setText("Select a show above to view its seat map.");
            seatMapContainer.revalidate();
            seatMapContainer.repaint();
            return;
        }

        seatMapHeaderLabel.setText(String.format(
                "SCREEN — %s (%s | %s)",
                selectedShow.getMovie().getTitle(),
                selectedShow.getHall().getName(),
                selectedShow.getShowTime()
        ));

        Seat[][] seats = selectedShow.getSeats();
        int rows = seats.length;
        int cols = rows > 0 ? seats[0].length : 0;
        JPanel gridPanel = new JPanel(new GridLayout(rows, cols, 6, 6));
        gridPanel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        double basePrice = selectedShow.getMovie().getBasePrice();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Seat seat = seats[r][c];
                JToggleButton seatBtn = new JToggleButton(seat.getSeatCode());
                seatBtn.setOpaque(true);
                seatBtn.setFocusPainted(false);
                seatBtn.setToolTipText(String.format(
                        "%s Seat ($%.2f)",
                        seat.getSeatType(),
                        seat.calculatePrice(basePrice)
                ));

                if (seat.isBooked()) {
                    seatBtn.setEnabled(false);
                    seatBtn.setBackground(COLOR_BOOKED);
                    selectedSeatCodes.remove(seat.getSeatCode());
                } else {
                    boolean isSelected = selectedSeatCodes.contains(seat.getSeatCode());
                    seatBtn.setSelected(isSelected);
                    seatBtn.setBackground(resolveSeatColor(seat, isSelected));
                    seatBtn.addActionListener(e -> {
                        boolean nowSelected = seatBtn.isSelected();
                        if (nowSelected) {
                            selectedSeatCodes.add(seat.getSeatCode());
                        } else {
                            selectedSeatCodes.remove(seat.getSeatCode());
                        }
                        seatBtn.setBackground(resolveSeatColor(seat, nowSelected));
                        updateLivePricePreview();
                    });
                }
                gridPanel.add(seatBtn);
            }
        }

        JPanel centerWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER));
        centerWrapper.add(gridPanel);
        seatMapContainer.add(centerWrapper, BorderLayout.CENTER);
        seatMapContainer.revalidate();
        seatMapContainer.repaint();
    }

    private Color resolveSeatColor(Seat seat, boolean selected) {
        if (selected) {
            return COLOR_SELECTED;
        }
        if (seat.getSeatType() != null && seat.getSeatType().toUpperCase().contains("VIP")) {
            return COLOR_VIP_AVAILABLE;
        }
        return COLOR_REGULAR_AVAILABLE;
    }

    private void updateLivePricePreview() {
        if (selectedSeatCodes.isEmpty()) {
            selectedSeatsLabel.setText("Selected Seats: None");
            totalPriceLabel.setText("Total Price: $0.00");
            return;
        }

        selectedSeatsLabel.setText("Selected Seats: " + String.join(", ", selectedSeatCodes));
        String showId = getSelectedShowId(showsTable, showsTableModel);
        if (showId == null) {
            totalPriceLabel.setText("Total Price: $0.00");
            return;
        }

        try {
            String rawName = customerNameField.getText().trim();
            String previewName = rawName.isEmpty() ? "Guest" : rawName;
            Customer previewCustomer = new Customer("PREVIEW", previewName, vipCheckBox.isSelected());
            double price = service.previewTotalPrice(previewCustomer, showId, new ArrayList<>(selectedSeatCodes));
            totalPriceLabel.setText(String.format("Total Price: $%.2f", price));
        } catch (BookingException | SeatUnavailableException | IllegalArgumentException ex) {
            totalPriceLabel.setText("Total Price: N/A");
        }
    }

    private Show findShowById(String showId) {
        if (showId == null) {
            return null;
        }
        for (Show show : service.getAvailableShows()) {
            if (show.getShowId().equals(showId)) {
                return show;
            }
        }
        return null;
    }

    private String getSelectedShowId(JTable table, DefaultTableModel model) {
        int row = table.getSelectedRow();
        if (row < 0 || row >= model.getRowCount()) {
            return null;
        }
        return String.valueOf(model.getValueAt(row, 0));
    }

    private DefaultTableModel createReadOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JLabel createLegendBadge(String text, Color color) {
        JLabel label = new JLabel(" " + text + " ");
        label.setOpaque(true);
        label.setBackground(color);
        label.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));
        return label;
    }

    private void addFormRow(JPanel panel, int row, String labelText, Component field) {
        GridBagConstraints labelGbc = new GridBagConstraints();
        labelGbc.gridx = 0;
        labelGbc.gridy = row;
        labelGbc.anchor = GridBagConstraints.WEST;
        labelGbc.insets = new Insets(4, 4, 4, 8);
        panel.add(new JLabel(labelText), labelGbc);

        GridBagConstraints fieldGbc = new GridBagConstraints();
        fieldGbc.gridx = 1;
        fieldGbc.gridy = row;
        fieldGbc.fill = GridBagConstraints.HORIZONTAL;
        fieldGbc.weightx = 1.0;
        fieldGbc.insets = new Insets(4, 4, 4, 4);
        panel.add(field, fieldGbc);
    }

    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private static final class MovieItem {
        private final Movie movie;

        private MovieItem(Movie movie) {
            this.movie = movie;
        }

        @Override
        public String toString() {
            return movie.getTitle() + " (" + movie.getMovieId() + ")";
        }
    }

    private static final class HallItem {
        private final CinemaHall hall;

        private HallItem(CinemaHall hall) {
            this.hall = hall;
        }

        @Override
        public String toString() {
            return hall.getName() + " [" + hall.getRows() + "x" + hall.getCols() + "]";
        }
    }
}
