import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;
import java.util.Date;

public class MovieTicketBookingSystem {

    public static void main(String[] args) {
        // Run the Swing GUI on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            // Set a modern look and feel
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            new LoginPage().setVisible(true);
        });
    }
}

// ============== DATABASE UTILITY ==============
class DatabaseManager {
    // --- IMPORTANT ---
    // Update these credentials with your actual MySQL database username and password.
    private static final String DB_URL = "jdbc:mysql://localhost:3306/movie_ticket_system";
    private static final String USER = "root"; // CHANGE THIS if your username is different
    private static final String PASS = "mysql"; // CHANGE THIS to your MySQL password

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, USER, PASS);
    }
}

// ============== MODEL CLASSES ==============
class User {
    private final int id;
    private final String username;

    public User(int id, String username) {
        this.id = id;
        this.username = username;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }
}

class Movie {
    final int id;
    final String title;
    final String genre;
    final int duration;
    final String posterUrl;

    public Movie(int id, String title, String genre, int duration, String posterUrl) {
        this.id = id;
        this.title = title;
        this.genre = genre;
        this.duration = duration;
        this.posterUrl = posterUrl;
    }
}

class Show {
    final int id;
    final int movieId;
    final Timestamp showTime;

    public Show(int id, int movieId, Timestamp showTime) {
        this.id = id;
        this.movieId = movieId;
        this.showTime = showTime;
    }
}

// ============== GUI FRAMES ==============

// --- LOGIN PAGE ---
class LoginPage extends JFrame {
    private final JTextField usernameField;
    private final JPasswordField passwordField;

    public LoginPage() {
        setTitle("User Login");
        setSize(400, 250);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        panel.add(new JLabel("Username:"));
        usernameField = new JTextField();
        panel.add(usernameField);

        panel.add(new JLabel("Password:"));
        passwordField = new JPasswordField();
        panel.add(passwordField);

        JButton loginButton = new JButton("Login");
        JButton registerButton = new JButton("Register");
        panel.add(loginButton);
        panel.add(registerButton);

        add(panel, BorderLayout.CENTER);

        loginButton.addActionListener(e -> handleLogin());
        registerButton.addActionListener(e -> handleRegister());
    }

    private void handleLogin() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username and password cannot be empty.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String sql = "SELECT id FROM users WHERE username = ? AND password = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            pstmt.setString(2, password); // Note: In a real app, use hashed passwords!
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                int userId = rs.getInt("id");
                User currentUser = new User(userId, username);
                JOptionPane.showMessageDialog(this, "Login successful!");
                dispose();
                new MovieListPage(currentUser).setVisible(true);
            } else {
                JOptionPane.showMessageDialog(this, "Invalid username or password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Database error during login.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void handleRegister() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Username and password cannot be empty for registration.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String checkUserSql = "SELECT id FROM users WHERE username = ?";
        String insertUserSql = "INSERT INTO users (username, password) VALUES (?, ?)";

        try (Connection conn = DatabaseManager.getConnection()) {
            // Check if user already exists
            try (PreparedStatement checkStmt = conn.prepareStatement(checkUserSql)) {
                checkStmt.setString(1, username);
                ResultSet rs = checkStmt.executeQuery();
                if (rs.next()) {
                    JOptionPane.showMessageDialog(this, "Username already exists.", "Registration Failed", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }

            // Insert new user
            try (PreparedStatement insertStmt = conn.prepareStatement(insertUserSql)) {
                insertStmt.setString(1, username);
                insertStmt.setString(2, password);
                int affectedRows = insertStmt.executeUpdate();
                if (affectedRows > 0) {
                    JOptionPane.showMessageDialog(this, "Registration successful! Please log in.", "Success", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    throw new SQLException("Creating user failed, no rows affected.");
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Database error during registration.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}

// --- MOVIE LIST PAGE ---
class MovieListPage extends JFrame {
    private final User currentUser;

    public MovieListPage(User user) {
        this.currentUser = user;
        setTitle("Available Movies");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Main panel with GridBagLayout for flexibility
        JPanel mainPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        // Header
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        JLabel headerLabel = new JLabel("Welcome, " + currentUser.getUsername() + "! Select a Movie");
        headerLabel.setFont(new Font("Arial", Font.BOLD, 24));
        mainPanel.add(headerLabel, gbc);

        // My Bookings Button
        gbc.gridy = 1;
        gbc.anchor = GridBagConstraints.EAST;
        JButton myBookingsButton = new JButton("View My Bookings");
        mainPanel.add(myBookingsButton, gbc);
        myBookingsButton.addActionListener(e -> {
             new MyBookingsPage(currentUser, this).setVisible(true);
             this.setVisible(false);
        });

        // Movies Panel
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;

        JPanel moviesPanel = new JPanel(new GridLayout(0, 4, 15, 15));
        moviesPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        loadMovies(moviesPanel);

        JScrollPane scrollPane = new JScrollPane(moviesPanel);
        mainPanel.add(scrollPane, gbc);

        add(mainPanel);
    }
    
    private void loadMovies(JPanel panel) {
        String sql = "SELECT * FROM movies";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Movie movie = new Movie(
                    rs.getInt("id"),
                    rs.getString("title"),
                    rs.getString("genre"),
                    rs.getInt("duration_minutes"),
                    rs.getString("poster_url")
                );
                panel.add(createMoviePanel(movie));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Failed to load movies from database.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JPanel createMoviePanel(Movie movie) {
        JPanel moviePanel = new JPanel();
        moviePanel.setLayout(new BoxLayout(moviePanel, BoxLayout.Y_AXIS));
        moviePanel.setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
        moviePanel.setBackground(Color.WHITE);

        // Movie Poster
        ImageIcon posterIcon;
        try {
            URL posterUrl = new URL(movie.posterUrl);
            posterIcon = new ImageIcon(posterUrl);
            Image image = posterIcon.getImage().getScaledInstance(150, 225, Image.SCALE_SMOOTH);
            posterIcon = new ImageIcon(image);
        } catch (Exception e) {
            // Fallback if URL is invalid or image can't be loaded
            // Create a placeholder image with a solid color
            BufferedImage placeholder = new BufferedImage(150, 225, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2d = placeholder.createGraphics();
            g2d.setColor(new Color(60, 63, 65)); // Dark gray color
            g2d.fillRect(0, 0, 150, 225);
            g2d.dispose();
            posterIcon = new ImageIcon(placeholder);
        }
        JLabel posterLabel = new JLabel(posterIcon);
        posterLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Movie Title
        JLabel titleLabel = new JLabel("<html><body style='width: 120px; text-align: center;'>" + movie.title + "</body></html>");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 14));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Book Button
        JButton bookButton = new JButton("Book Now");
        bookButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        bookButton.addActionListener(e -> showTimings(movie));
        
        moviePanel.add(posterLabel);
        moviePanel.add(Box.createRigidArea(new Dimension(0, 5)));
        moviePanel.add(titleLabel);
        moviePanel.add(Box.createRigidArea(new Dimension(0, 5)));
        moviePanel.add(bookButton);
        moviePanel.add(Box.createRigidArea(new Dimension(0, 10)));

        return moviePanel;
    }

    private void showTimings(Movie movie) {
        String sql = "SELECT * FROM shows WHERE movie_id = ? AND show_time > NOW() ORDER BY show_time";
        List<Show> shows = new ArrayList<>();
        
        try(Connection conn = DatabaseManager.getConnection();
            PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, movie.id);
            ResultSet rs = pstmt.executeQuery();
            while(rs.next()){
                shows.add(new Show(rs.getInt("id"), rs.getInt("movie_id"), rs.getTimestamp("show_time")));
            }

            if(shows.isEmpty()){
                JOptionPane.showMessageDialog(this, "No upcoming shows available for this movie.", "Sorry", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            // Create a dialog to show timings
            JDialog timingsDialog = new JDialog(this, "Select a Show for " + movie.title, true);
            timingsDialog.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 10));
            timingsDialog.setSize(400, 150);

            SimpleDateFormat sdf = new SimpleDateFormat("EEE, MMM d, yyyy 'at' h:mm a");
            for(Show show : shows) {
                JButton timeButton = new JButton(sdf.format(show.showTime));
                timeButton.addActionListener(e -> {
                    timingsDialog.dispose();
                    this.setVisible(false);
                    new SeatSelectionPage(currentUser, movie, show, this).setVisible(true);
                });
                timingsDialog.add(timeButton);
            }
            
            timingsDialog.setLocationRelativeTo(this);
            timingsDialog.setVisible(true);

        } catch(SQLException ex){
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error fetching show timings.", "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}


// --- SEAT SELECTION PAGE ---
class SeatSelectionPage extends JFrame {
    private static final int SEAT_ROWS = 10;
    private static final int SEAT_COLS = 10;
    private static final Color AVAILABLE_COLOR = new Color(76, 175, 80);
    private static final Color BOOKED_COLOR = new Color(244, 67, 54);
    private static final Color SELECTED_COLOR = new Color(33, 150, 243);

    private final User currentUser;
    private final Movie movie;
    private final Show show;
    private final JFrame parentFrame;
    private final List<String> selectedSeats = new ArrayList<>();
    private final List<String> bookedSeats = new ArrayList<>();

    public SeatSelectionPage(User user, Movie movie, Show show, JFrame parent) {
        this.currentUser = user;
        this.movie = movie;
        this.show = show;
        this.parentFrame = parent;

        setTitle("Seat Selection for " + movie.title);
        setSize(800, 700);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Load already booked seats for this show
        loadBookedSeats();

        // Main Panel
        JPanel mainPanel = new JPanel(new BorderLayout(20, 20));
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Header
        SimpleDateFormat sdf = new SimpleDateFormat("h:mm a, EEE, MMM d");
        JLabel headerLabel = new JLabel("Select your seats for " + movie.title + " at " + sdf.format(show.showTime), SwingConstants.CENTER);
        headerLabel.setFont(new Font("Arial", Font.BOLD, 18));
        mainPanel.add(headerLabel, BorderLayout.NORTH);
        
        // Seats Panel
        JPanel seatsPanel = new JPanel(new GridLayout(SEAT_ROWS, SEAT_COLS, 5, 5));
        createSeatButtons(seatsPanel);
        
        // Center panel to hold the seats and screen line
        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        JLabel screenLabel = new JLabel("------------- SCREEN THIS WAY -------------");
        screenLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        screenLabel.setFont(new Font("Arial", Font.BOLD, 14));
        screenLabel.setForeground(Color.DARK_GRAY);
        
        centerPanel.add(screenLabel);
        centerPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        centerPanel.add(seatsPanel);

        mainPanel.add(centerPanel, BorderLayout.CENTER);
        
        // Legend Panel
        JPanel legendPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        legendPanel.add(createLegendItem("Available", AVAILABLE_COLOR));
        legendPanel.add(createLegendItem("Booked", BOOKED_COLOR));
        legendPanel.add(createLegendItem("Selected", SELECTED_COLOR));
        
        // Footer (Confirmation) Panel
        JPanel footerPanel = new JPanel(new BorderLayout());
        JButton confirmButton = new JButton("Confirm Booking");
        confirmButton.setFont(new Font("Arial", Font.BOLD, 16));
        confirmButton.addActionListener(e -> processBooking());
        
        footerPanel.add(legendPanel, BorderLayout.NORTH);
        footerPanel.add(confirmButton, BorderLayout.SOUTH);
        
        mainPanel.add(footerPanel, BorderLayout.SOUTH);
        
        add(mainPanel);

        // Handle window closing
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                parentFrame.setVisible(true);
            }
        });
    }

    private void loadBookedSeats() {
        String sql = "SELECT seat_number FROM booked_seats WHERE show_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, show.id);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                bookedSeats.add(rs.getString("seat_number"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading booked seats.", "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void createSeatButtons(JPanel panel) {
        for (int i = 0; i < SEAT_ROWS; i++) {
            for (int j = 0; j < SEAT_COLS; j++) {
                char rowChar = (char) ('A' + i);
                int seatNum = j + 1;
                String seatId = rowChar + String.valueOf(seatNum);
                
                JToggleButton seatButton = new JToggleButton(seatId);
                seatButton.setMargin(new Insets(2, 2, 2, 2));
                seatButton.setFont(new Font("Arial", Font.BOLD, 10));

                if (bookedSeats.contains(seatId)) {
                    seatButton.setBackground(BOOKED_COLOR);
                    seatButton.setEnabled(false);
                } else {
                    seatButton.setBackground(AVAILABLE_COLOR);
                    seatButton.addActionListener(e -> {
                        if (seatButton.isSelected()) {
                            seatButton.setBackground(SELECTED_COLOR);
                            selectedSeats.add(seatId);
                        } else {
                            seatButton.setBackground(AVAILABLE_COLOR);
                            selectedSeats.remove(seatId);
                        }
                    });
                }
                panel.add(seatButton);
            }
        }
    }

    private JPanel createLegendItem(String text, Color color) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        JPanel colorBox = new JPanel();
        colorBox.setPreferredSize(new Dimension(15, 15));
        colorBox.setBackground(color);
        colorBox.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        item.add(colorBox);
        item.add(new JLabel(text));
        return item;
    }

    private void processBooking() {
        if (selectedSeats.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select at least one seat.", "No Seats Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String confirmationMessage = "Confirm booking for " + selectedSeats.size() + " seat(s): " + String.join(", ", selectedSeats) + "?";
        int choice = JOptionPane.showConfirmDialog(this, confirmationMessage, "Confirm Booking", JOptionPane.YES_NO_OPTION);

        if (choice == JOptionPane.YES_OPTION) {
            Connection conn = null;
            try {
                conn = DatabaseManager.getConnection();
                conn.setAutoCommit(false); // Start transaction

                // 1. Insert into bookings table
                String bookingSql = "INSERT INTO bookings (user_id, show_id, number_of_seats) VALUES (?, ?, ?)";
                int bookingId;
                try (PreparedStatement bookingPstmt = conn.prepareStatement(bookingSql, Statement.RETURN_GENERATED_KEYS)) {
                    bookingPstmt.setInt(1, currentUser.getId());
                    bookingPstmt.setInt(2, show.id);
                    bookingPstmt.setInt(3, selectedSeats.size());
                    bookingPstmt.executeUpdate();

                    ResultSet generatedKeys = bookingPstmt.getGeneratedKeys();
                    if (generatedKeys.next()) {
                        bookingId = generatedKeys.getInt(1);
                    } else {
                        throw new SQLException("Creating booking failed, no ID obtained.");
                    }
                }

                // 2. Insert into booked_seats table
                String seatsSql = "INSERT INTO booked_seats (booking_id, show_id, seat_number) VALUES (?, ?, ?)";
                try (PreparedStatement seatsPstmt = conn.prepareStatement(seatsSql)) {
                    for (String seat : selectedSeats) {
                        seatsPstmt.setInt(1, bookingId);
                        seatsPstmt.setInt(2, show.id);
                        seatsPstmt.setString(3, seat);
                        seatsPstmt.addBatch();
                    }
                    seatsPstmt.executeBatch();
                }

                conn.commit(); // Commit transaction

                JOptionPane.showMessageDialog(this, "Booking successful! Your booking ID is " + bookingId, "Success", JOptionPane.INFORMATION_MESSAGE);
                dispose();
                parentFrame.setVisible(true);

            } catch (SQLException ex) {
                if (conn != null) {
                    try {
                        conn.rollback(); // Rollback on error
                    } catch (SQLException e) {
                        e.printStackTrace();
                    }
                }
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "A database error occurred. It's possible one of the seats was just booked. Please try again.", "Booking Failed", JOptionPane.ERROR_MESSAGE);
            } finally {
                if (conn != null) {
                    try {
                        conn.setAutoCommit(true);
                        conn.close();
                    } catch (SQLException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
}

// --- MY BOOKINGS PAGE ---
class MyBookingsPage extends JFrame {

    private final User currentUser;
    private final JFrame parentFrame;
    private JTable bookingsTable;
    private final String[] columnNames = {"Booking ID", "Movie Title", "Show Time", "Seats", "Status"};

    public MyBookingsPage(User user, JFrame parent) {
        this.currentUser = user;
        this.parentFrame = parent;
        
        setTitle("My Bookings");
        setSize(800, 400);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        loadUserBookings();
        
        JScrollPane scrollPane = new JScrollPane(bookingsTable);
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        JButton cancelButton = new JButton("Cancel Selected Booking");
        cancelButton.addActionListener(e -> cancelSelectedBooking());
        
        mainPanel.add(cancelButton, BorderLayout.SOUTH);
        
        add(mainPanel);

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent windowEvent) {
                parentFrame.setVisible(true);
            }
        });
    }

    private void loadUserBookings() {
        String sql = "SELECT b.id, m.title, s.show_time, b.status " +
                     "FROM bookings b " +
                     "JOIN shows s ON b.show_id = s.id " +
                     "JOIN movies m ON s.movie_id = m.id " +
                     "WHERE b.user_id = ? ORDER BY s.show_time DESC";

        Vector<Vector<Object>> data = new Vector<>();

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, currentUser.getId());
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                Vector<Object> row = new Vector<>();
                int bookingId = rs.getInt("id");
                row.add(bookingId);
                row.add(rs.getString("title"));
                row.add(new SimpleDateFormat("EEE, MMM d, yyyy 'at' h:mm a").format(rs.getTimestamp("show_time")));
                
                // Fetch seats for this booking
                row.add(getSeatsForBooking(conn, bookingId));
                
                row.add(rs.getString("status"));
                data.add(row);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error loading bookings.", "Database Error", JOptionPane.ERROR_MESSAGE);
        }

        bookingsTable = new JTable(data, new Vector<>(List.of(columnNames)));
        bookingsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    }

    private String getSeatsForBooking(Connection conn, int bookingId) throws SQLException {
        String sql = "SELECT seat_number FROM booked_seats WHERE booking_id = ?";
        List<String> seats = new ArrayList<>();
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, bookingId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                seats.add(rs.getString("seat_number"));
            }
        }
        return String.join(", ", seats);
    }
    
    private void cancelSelectedBooking() {
        int selectedRow = bookingsTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a booking to cancel.", "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int bookingId = (int) bookingsTable.getValueAt(selectedRow, 0);
        String status = (String) bookingsTable.getValueAt(selectedRow, 4);

        if ("CANCELLED".equalsIgnoreCase(status)) {
            JOptionPane.showMessageDialog(this, "This booking is already cancelled.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to cancel booking ID: " + bookingId + "?",
                "Confirm Cancellation", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            Connection conn = null;
            try {
                conn = DatabaseManager.getConnection();
                conn.setAutoCommit(false);

                // 1. Delete from booked_seats first due to foreign key constraint
                String deleteSeatsSql = "DELETE FROM booked_seats WHERE booking_id = ?";
                try(PreparedStatement pstmt = conn.prepareStatement(deleteSeatsSql)){
                    pstmt.setInt(1, bookingId);
                    pstmt.executeUpdate();
                }

                // 2. Update the status in the bookings table
                String updateBookingSql = "UPDATE bookings SET status = 'CANCELLED' WHERE id = ?";
                 try(PreparedStatement pstmt = conn.prepareStatement(updateBookingSql)){
                    pstmt.setInt(1, bookingId);
                    int affectedRows = pstmt.executeUpdate();
                     if (affectedRows == 0) {
                        throw new SQLException("Cancellation failed, no booking found with that ID.");
                    }
                }
                
                conn.commit();
                JOptionPane.showMessageDialog(this, "Booking " + bookingId + " cancelled successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                
                // Refresh the table
                dispose();
                new MyBookingsPage(currentUser, parentFrame).setVisible(true);

            } catch (SQLException ex) {
                if (conn != null) {
                    try {
                        conn.rollback();
                    } catch (SQLException e) {
                        e.printStackTrace();
                    }
                }
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Failed to cancel booking.", "Error", JOptionPane.ERROR_MESSAGE);
            } finally {
                 if (conn != null) {
                    try {
                        conn.setAutoCommit(true);
                        conn.close();
                    } catch (SQLException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
}

