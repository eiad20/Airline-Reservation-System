package airline.ui;

import airline.exceptions.InvalidInputException;
import airline.flights.Aircraft;
import airline.flights.Airline;
import airline.flights.DomesticFlight;
import airline.flights.Flight;
import airline.flights.FlightComparators;
import airline.flights.FlightManager;
import airline.flights.InternationalFlight;
import airline.util.SortUtils;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Flight search UI and search controller.
 */
public class FlightSearchPanel extends JPanel {
    private static final Color NAVY = new Color(17, 39, 78);
    private static final Color BLUE = new Color(44, 99, 214);
    private static final Color INK = new Color(31, 45, 70);
    private static final Color MUTED = new Color(118, 132, 154);
    private static final Color CANVAS = new Color(246, 248, 252);
    private static final Color LINE = new Color(229, 234, 242);
    private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 13);

    private final FlightManager flightManager;
    private final JTextField originField = new RoundedTextField("e.g. Cairo");
    private final JTextField destinationField = new RoundedTextField("e.g. Frankfurt");
    private final JComboBox<String> sortBox = new JComboBox<>(
            new String[]{"Departure", "Price", "Duration", "Destination"});
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"FLIGHT", "ROUTE", "DEPARTURE", "ARRIVAL", "PRICE", "AIRCRAFT"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JLabel resultCount = new JLabel();

    /**
     * Creates a flight search panel backed by the given {@link FlightManager}.
     *
     * @param flightManager flight manager used for queries and sorting
     * @throws InvalidInputException if {@code flightManager} is {@code null}
     */
    public FlightSearchPanel(FlightManager flightManager) {
        if (flightManager == null) {
            throw new InvalidInputException("FlightManager cannot be null.");
        }
        this.flightManager = flightManager;
        buildUi();
        refreshFlights();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 22));
        setBackground(CANVAS);
        setBorder(new EmptyBorder(26, 34, 30, 34));
        add(createHero(), BorderLayout.NORTH);

        RoundedPanel searchCard = new RoundedPanel(Color.WHITE, 20);
        searchCard.setLayout(new BorderLayout(0, 16));
        searchCard.setBorder(new EmptyBorder(20, 22, 22, 22));

        JPanel searchTitle = new JPanel(new BorderLayout());
        searchTitle.setOpaque(false);
        searchTitle.add(makeLabel("Find your next flight", 18, Font.BOLD, INK), BorderLayout.WEST);
        searchTitle.add(makeLabel("Search by city or airport", 12, Font.PLAIN, MUTED), BorderLayout.EAST);
        searchCard.add(searchTitle, BorderLayout.NORTH);

        JPanel filters = new JPanel(new GridBagLayout());
        filters.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = 0;
        constraints.insets = new Insets(0, 0, 0, 12);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        addFilter(filters, constraints, "FROM", originField);
        addFilter(filters, constraints, "TO", destinationField);
        styleComboBox(sortBox);
        addFilter(filters, constraints, "SORT BY", sortBox);

        JButton searchButton = new RoundedButton("Search flights", BLUE);
        constraints.gridx++;
        constraints.weightx = 0;
        constraints.insets = new Insets(20, 0, 0, 0);
        filters.add(searchButton, constraints);
        searchCard.add(filters, BorderLayout.CENTER);

        RoundedPanel resultsCard = new RoundedPanel(Color.WHITE, 20);
        resultsCard.setLayout(new BorderLayout(0, 14));
        resultsCard.setBorder(new EmptyBorder(20, 22, 18, 22));
        JPanel resultsTitle = new JPanel(new BorderLayout());
        resultsTitle.setOpaque(false);
        resultsTitle.add(makeLabel("Available flights", 18, Font.BOLD, INK), BorderLayout.WEST);
        resultCount.setFont(BODY_FONT);
        resultCount.setForeground(MUTED);
        resultsTitle.add(resultCount, BorderLayout.EAST);
        resultsCard.add(resultsTitle, BorderLayout.NORTH);

        JTable table = createTable();
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(LINE));
        scrollPane.getViewport().setBackground(Color.WHITE);
        resultsCard.add(scrollPane, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);
        content.add(searchCard, BorderLayout.NORTH);
        content.add(resultsCard, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);

        searchButton.addActionListener(event -> refreshFlights());
        originField.addActionListener(event -> refreshFlights());
        destinationField.addActionListener(event -> refreshFlights());
    }

    private void refreshFlights() {
        tableModel.setRowCount(0);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEE, MMM d  •  HH:mm");
        List<Flight> flights = searchFlights(
                originField.getText(),
                destinationField.getText(),
                null,
                (String) sortBox.getSelectedItem());
        for (Flight flight : flights) {
            tableModel.addRow(new Object[]{
                    flight.getFlightId() + "  ·  " + flight.getAirline().getCode(),
                    flight.getOrigin() + "  →  " + flight.getDestination(),
                    flight.getDepartureTime().format(formatter),
                    flight.getArrivalTime().format(formatter),
                    String.format(Locale.ROOT, "$%.2f", flight.calculatePrice()),
                    flight.getAircraft().getModel()
            });
        }
        resultCount.setText(flights.size() + (flights.size() == 1 ? " flight found" : " flights found"));
    }

    private static JPanel createHero() {
        RoundedPanel hero = new RoundedPanel(NAVY, 24);
        hero.setLayout(new BorderLayout());
        hero.setBorder(new EmptyBorder(24, 28, 25, 28));
        JPanel titles = new JPanel(new BorderLayout(0, 7));
        titles.setOpaque(false);
        titles.add(makeLabel("AIRLINE RESERVATION", 11, Font.BOLD, new Color(174, 197, 242)),
                BorderLayout.NORTH);
        titles.add(makeLabel("Where would you like to go?", 26, Font.BOLD, Color.WHITE),
                BorderLayout.CENTER);
        titles.add(makeLabel("Explore routes and find a flight that fits your plans.",
                14, Font.PLAIN, new Color(216, 225, 241)), BorderLayout.SOUTH);
        hero.add(titles, BorderLayout.WEST);
        hero.add(new TakeoffPlaneIcon(), BorderLayout.EAST);
        return hero;
    }

    private static void addFilter(
            JPanel panel, GridBagConstraints constraints, String title, java.awt.Component field) {
        JPanel filter = new JPanel(new BorderLayout(0, 7));
        filter.setOpaque(false);
        filter.add(makeLabel(title, 10, Font.BOLD, MUTED), BorderLayout.NORTH);
        filter.add(field, BorderLayout.CENTER);
        constraints.gridx++;
        panel.add(filter, constraints);
    }

    private JTable createTable() {
        JTable table = new JTable(tableModel);
        table.setRowHeight(48);
        table.setFont(BODY_FONT);
        table.setForeground(INK);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(new Color(232, 240, 255));
        table.setSelectionForeground(INK);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 42));
        header.setFont(new Font("SansSerif", Font.BOLD, 10));
        header.setForeground(MUTED);
        header.setBackground(new Color(249, 250, 253));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(
                    JTable source, Object value, boolean selected, boolean focus, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focus, row, column);
                setBorder(new EmptyBorder(0, 12, 0, 8));
                setBackground(selected ? source.getSelectionBackground()
                        : row % 2 == 0 ? Color.WHITE : new Color(251, 252, 254));
                setForeground(column == 4 ? BLUE : INK);
                setFont(column == 4 ? new Font("SansSerif", Font.BOLD, 13) : BODY_FONT);
                return this;
            }
        };
        for (int column = 0; column < table.getColumnCount(); column++) {
            table.getColumnModel().getColumn(column).setCellRenderer(renderer);
        }
        return table;
    }

    private static void styleComboBox(JComboBox<String> comboBox) {
        comboBox.setFont(BODY_FONT);
        comboBox.setForeground(INK);
        comboBox.setBackground(Color.WHITE);
        comboBox.setPreferredSize(new Dimension(150, 42));
        comboBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE),
                new EmptyBorder(0, 8, 0, 8)));
        comboBox.setFocusable(false);
    }

    private static JLabel makeLabel(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", style, size));
        label.setForeground(color);
        return label;
    }

    /**
     * Opens this screen directly with example flights for previewing the UI.
     */
    public static void main(String[] args) {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Airline Reservation System");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new FlightSearchPanel(createDemoFlights()));
            frame.setMinimumSize(new Dimension(900, 620));
            frame.setSize(1120, 740);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    private static FlightManager createDemoFlights() {
        FlightManager manager = new FlightManager();
        Airline egyptAir = new Airline("EgyptAir", "MS");
        Airline lufthansa = new Airline("Lufthansa", "LH");
        Aircraft a320 = new Aircraft("Airbus A320", 180, 6);
        Aircraft b787 = new Aircraft("Boeing 787", 250, 9);
        LocalDateTime tomorrow = LocalDateTime.now().plusDays(1)
                .withMinute(0).withSecond(0).withNano(0);
        manager.addFlight(new DomesticFlight(
                "MS101", "Cairo", "Aswan",
                tomorrow.withHour(10), tomorrow.withHour(11).withMinute(30),
                150.0, a320, egyptAir));
        manager.addFlight(new InternationalFlight(
                "LH581", "Cairo", "Frankfurt",
                tomorrow.withHour(8), tomorrow.withHour(12).withMinute(30),
                400.0, b787, lufthansa, true, 85.0));
        return manager;
    }

    private static final class TakeoffPlaneIcon extends JPanel {
        private TakeoffPlaneIcon() {
            setOpaque(false);
            setPreferredSize(new Dimension(54, 48));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(42, 65, 107));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            Graphics2D plane = (Graphics2D) g.create();
            plane.translate(getWidth() / 2.0, getHeight() / 2.0);
            plane.rotate(Math.toRadians(15));
            plane.setColor(Color.WHITE);
            java.awt.geom.Path2D.Double silhouette = new java.awt.geom.Path2D.Double();
            silhouette.moveTo(0, -16);
            silhouette.lineTo(3, -3);
            silhouette.lineTo(15, 4);
            silhouette.lineTo(15, 7);
            silhouette.lineTo(3, 4);
            silhouette.lineTo(4, 13);
            silhouette.lineTo(8, 16);
            silhouette.lineTo(8, 18);
            silhouette.lineTo(0, 15);
            silhouette.lineTo(-8, 18);
            silhouette.lineTo(-8, 16);
            silhouette.lineTo(-4, 13);
            silhouette.lineTo(-3, 4);
            silhouette.lineTo(-15, 7);
            silhouette.lineTo(-15, 4);
            silhouette.lineTo(-3, -3);
            silhouette.closePath();
            plane.fill(silhouette);
            plane.dispose();
            g.dispose();
        }
    }

    private static final class RoundedPanel extends JPanel {
        private final Color fill;
        private final int radius;

        private RoundedPanel(Color fill, int radius) {
            this.fill = fill;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class RoundedTextField extends JTextField {
        private final String placeholder;

        private RoundedTextField(String placeholder) {
            this.placeholder = placeholder;
            setFont(BODY_FONT);
            setForeground(INK);
            setPreferredSize(new Dimension(160, 42));
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Color.WHITE);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g.setColor(LINE);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.dispose();
            super.paintComponent(graphics);
            if (getText().isEmpty() && !isFocusOwner()) {
                Graphics2D hint = (Graphics2D) graphics.create();
                hint.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                hint.setColor(MUTED);
                hint.setFont(getFont());
                hint.drawString(placeholder, 12, (getHeight() + getFontMetrics(getFont()).getAscent()) / 2 - 2);
                hint.dispose();
            }
        }
    }

    private static final class RoundedButton extends JButton {
        private final Color fill;

        private RoundedButton(String text, Color fill) {
            super(text);
            this.fill = fill;
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setForeground(Color.WHITE);
            setPreferredSize(new Dimension(150, 42));
            setBorder(new EmptyBorder(0, 14, 0, 14));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getModel().isRollover() ? fill.darker() : fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /**
     * Searches flights by origin, destination, and optional date, then applies a sort order.
     *
     * @param origin      origin filter
     * @param destination destination filter
     * @param date        departure date filter
     * @param sortOption  sort key ("price", "departure", "duration", or "destination")
     * @return matching sorted flights
     */
    public List<Flight> searchFlights(String origin, String destination, LocalDate date, String sortOption) {
        List<Flight> results = flightManager.search(origin, destination, date);
        SortUtils.sort(results, comparatorFor(sortOption));
        return results;
    }

    /**
     * Searches flights by free-text keyword and applies the selected sort order.
     *
     * @param keyword    search keyword
     * @param sortOption sort key ("price", "departure", "duration", or "destination")
     * @return matching sorted flights
     */
    public List<Flight> searchByKeyword(String keyword, String sortOption) {
        List<Flight> results = flightManager.search(keyword);
        SortUtils.sort(results, comparatorFor(sortOption));
        return results;
    }

    /**
     * Resolves a UI sort option name into the corresponding {@link Flight} comparator.
     *
     * @param sortOption sort key ({@code "price"}, {@code "duration"}, {@code "destination"}, or {@code "departure"})
     * @return matching {@link Comparator}, defaulting to departure order
     */
    private static Comparator<Flight> comparatorFor(String sortOption) {
        if (sortOption == null) {
            return FlightComparators.byDeparture();
        }
        return switch (sortOption.trim().toLowerCase(Locale.ROOT)) {
            case "price" -> FlightComparators.byPrice();
            case "duration" -> FlightComparators.byDuration();
            case "destination" -> FlightComparators.byDestination();
            default -> FlightComparators.byDeparture();
        };
    }
}
