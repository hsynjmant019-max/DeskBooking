package com.mycompany.deskbooking.client;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.concurrent.ExecutionException;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class MainFrame extends JFrame implements ActionListener {

    private static final String HOST = "localhost";
    private static final int PORT = 5000;

    private static final Color NAVY = new Color(30, 41, 82);
    private static final Color LIGHT_BLUE = new Color(214, 224, 255);
    private static final Color BLUE = new Color(59, 91, 219);
    private static final Color GREEN = new Color(18, 150, 110);
    private static final Color RED = new Color(214, 64, 69);
    private static final Color BACKGROUND = new Color(240, 243, 250);

    private JTextField txtUser = new JTextField();
    private JButton btnConnect = new JButton("Connect");
    private JLabel lblStatus = new JLabel("Not connected");
    private JComboBox<String> cmbType = new JComboBox<>(new String[]{"ALL", "DESK", "ROOM"});
    private JButton btnRefresh = new JButton("Refresh");

    private DefaultTableModel spacesModel = createModel("ID", "NAME", "Type", "Info");
    private JTable tblSpaces = new JTable(spacesModel);

    private JLabel lblSelected = new JLabel("Selected: (click a space)");
    private JTextField txtDate = new JTextField(LocalDate.now().toString());
    private JComboBox<String> cmbFrom = new JComboBox<>();
    private JComboBox<String> cmbTo = new JComboBox<>();
    private JButton btnBook = new JButton("Book");

    private DefaultTableModel bookingsModel = createModel("NO.", "Space", "Date", "From", "To");
    private JTable tblBookings = new JTable(bookingsModel);
    private JButton btnCancel = new JButton("Cancel booking");

    private int userId = -1;
    private int selectedSpaceId = -1;

    private final BookingClient client = new BookingClient();


    private final String host;

public MainFrame() {
    this("Co-Working Space booking", "localhost");
}

public MainFrame(String title, String host) {
    super(title);
    this.host = (host == null || host.trim().isEmpty()) ? "localhost" : host.trim();
    buildUI();
    setSessionControlsEnabled(false);
    addWindowListener(new WindowAdapter() {
        @Override
        public void windowClosing(WindowEvent e) {
            client.close();
        }
    });
}

   

    private interface Work<T> {
        T run() throws Exception;
    }

    private interface OnDone<T> {
        void show(T result);
    }

    private static class ScreenData {
        int userId;
        int bookingId;
        ArrayList<String[]> spaces;
        ArrayList<String[]> bookings;
    }

    private <T> void runInBackground(Work<T> work, OnDone<T> onDone) {
        setBusy(true);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.run();
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    onDone.show(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    String message = (cause != null && cause.getMessage() != null)
                            ? cause.getMessage()
                            : (cause != null ? cause.toString() : "Unexpected error");
                    showMessage(message);
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        btnConnect.setEnabled(!busy);
        boolean loggedIn = userId != -1;
        btnRefresh.setEnabled(!busy && loggedIn);
        btnBook.setEnabled(!busy && loggedIn);
        btnCancel.setEnabled(!busy && loggedIn);
        setCursor(busy ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
    }

    private void setSessionControlsEnabled(boolean enabled) {
        btnRefresh.setEnabled(enabled);
        btnBook.setEnabled(enabled);
        btnCancel.setEnabled(enabled);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnConnect) {
            connect();
        } else if (userId == -1 || !client.isConnected()) {
            userId = -1;
            setSessionControlsEnabled(false);
            lblStatus.setText("Not connected");
            showMessage("Please connect first");
        } else if (e.getSource() == btnRefresh) {
            refresh();
        } else if (e.getSource() == btnBook) {
            book();
        } else if (e.getSource() == btnCancel) {
            cancelBooking();
        }
    }

    private void connect() {
        String userName = txtUser.getText().trim();
        if (userName.isEmpty()) {
            showMessage("Enter a user name");
            return;
        }
        userId = -1;
        setSessionControlsEnabled(false);
        lblStatus.setText("Connecting...");
        String type = cmbType.getSelectedItem().toString();

        runInBackground(() -> {
            client.connect(HOST, PORT);
            ScreenData data = new ScreenData();
            data.userId = client.login(userName);
            data.spaces = client.getSpaces(type);
            data.bookings = client.getMyBookings(data.userId);
            return data;
        }, data -> {
            userId = data.userId;
            setSessionControlsEnabled(true);
            lblStatus.setText("Connected as " + userName + " (ID: " + userId + ")");
            fillSpaces(data.spaces);
            fillBookings(data.bookings);
        });
    }

    private void refresh() {
        int id = userId;
        String type = cmbType.getSelectedItem().toString();
        runInBackground(() -> {
            ScreenData data = new ScreenData();
            data.userId = id;
            data.spaces = client.getSpaces(type);
            data.bookings = client.getMyBookings(id);
            return data;
        }, data -> {
            fillSpaces(data.spaces);
            fillBookings(data.bookings);
        });
    }

    private void book() {
        if (selectedSpaceId == -1) {
            showMessage("Click a space first.");
            return;
        }
        String date = txtDate.getText().trim();
        try {
            LocalDate day = LocalDate.parse(date);
            if (day.isBefore(LocalDate.now())) {
                showMessage("Date is in the past.");
                return;
            }
        } catch (Exception ex) {
            showMessage("Write the date like " + LocalDate.now());
            return;
        }

        String from = cmbFrom.getSelectedItem().toString();
        String to = cmbTo.getSelectedItem().toString();
        if (from.compareTo(to) >= 0) {
            showMessage("End time must be after start time.");
            return;
        }

        int id = userId;
        int spaceId = selectedSpaceId;
        runInBackground(() -> {
            int bookingId = client.book(id, spaceId, date, from, to);
            ScreenData data = new ScreenData();
            data.userId = id;
            data.bookingId = bookingId;
            data.bookings = client.getMyBookings(id);
            return data;
        }, data -> {
            showMessage("Booked successfully. No. " + data.bookingId);
            fillBookings(data.bookings);
        });
    }

    private void cancelBooking() {
        int row = tblBookings.getSelectedRow();
        if (row < 0) {
            showMessage("Select a booking first.");
            return;
        }
        int bookingId;
        try {
            bookingId = Integer.parseInt(bookingsModel.getValueAt(row, 0).toString());
        } catch (NumberFormatException ex) {
            showMessage("Invalid booking selection.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Cancel booking " + bookingId + "?", "Confirm",
                JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        int id = userId;
        runInBackground(() -> {
            client.cancel(id, bookingId);
            return client.getMyBookings(id);
        }, this::fillBookings);
    }

    private void fillSpaces(ArrayList<String[]> spaces) {
        spacesModel.setRowCount(0);
        for (String[] row : spaces) {
            spacesModel.addRow(row);
        }
        selectedSpaceId = -1;
        lblSelected.setText("Selected: (click a space)");
    }

    private void fillBookings(ArrayList<String[]> bookings) {
        bookingsModel.setRowCount(0);
        for (String[] row : bookings) {
            bookingsModel.addRow(row);
        }
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message);
        if (userId == -1 || !client.isConnected()) {
            userId = -1;
            setSessionControlsEnabled(false);
            lblStatus.setText("Not connected");
        }
    }

    private void buildUI() {
        JPanel panel = new JPanel(null);
        panel.setPreferredSize(new java.awt.Dimension(744, 610));

        addHeader(panel);
        add(panel, new JLabel("User:"), 10, 80, 45, 25);
        add(panel, txtUser, 55, 80, 130, 25);
        add(panel, btnConnect, 195, 80, 100, 25);
        add(panel, lblStatus, 310, 80, 420, 25);

        add(panel, new JLabel("Type:"), 10, 115, 45, 25);
        add(panel, cmbType, 55, 115, 130, 25);
        add(panel, btnRefresh, 195, 115, 100, 25);

        add(panel, new JScrollPane(tblSpaces), 10, 150, 440, 220);

        int[] widths = {40, 100, 70, 230};
        for (int i = 0; i < widths.length; i++) {
            tblSpaces.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        tblSpaces.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        for (int h = 8; h <= 18; h++) {
            String time = String.format("%02d:00", h);
            if (h < 18) {
                cmbFrom.addItem(time);
            }
            if (h > 8) {
                cmbTo.addItem(time);
            }
        }
        add(panel, lblSelected, 465, 150, 270, 25);
        add(panel, new JLabel("Date:"), 465, 185, 50, 25);
        add(panel, txtDate, 520, 185, 210, 25);
        add(panel, new JLabel("From:"), 465, 220, 50, 25);
        add(panel, cmbFrom, 520, 220, 210, 25);
        add(panel, new JLabel("To:"), 465, 255, 50, 25);
        add(panel, cmbTo, 520, 255, 210, 25);
        add(panel, btnBook, 520, 295, 210, 30);

        add(panel, new JLabel("My bookings"), 10, 380, 200, 25);
        add(panel, new JScrollPane(tblBookings), 10, 405, 720, 150);
        add(panel, btnCancel, 580, 565, 150, 30);
        tblBookings.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        btnConnect.addActionListener(this);
        btnRefresh.addActionListener(this);
        btnBook.addActionListener(this);
        btnCancel.addActionListener(this);

        tblSpaces.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            int row = tblSpaces.getSelectedRow();
            if (row >= 0) {
                selectedSpaceId = Integer.parseInt(spacesModel.getValueAt(row, 0).toString());
                lblSelected.setText("Selected: " + spacesModel.getValueAt(row, 1));
            }
        });

        applyColors(panel);

        setContentPane(panel);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    private void addHeader(JPanel panel) {
        JPanel header = new JPanel(null);
        header.setBackground(NAVY);

        JLabel title = new JLabel("Co-Working Space");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        add(header, title, 15, 8, 400, 30);

        JLabel subtitle = new JLabel("Book your desk or meeting room");
        subtitle.setForeground(LIGHT_BLUE);
        add(header, subtitle, 15, 36, 400, 20);

        add(panel, header, 0, 0, 744, 65);
    }

    private void add(JPanel p, JComponent c, int x, int y, int w, int h) {
        c.setBounds(x, y, w, h);
        p.add(c);
    }

    private static DefaultTableModel createModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void applyColors(JPanel panel) {
        panel.setBackground(BACKGROUND);
        for (Component c : panel.getComponents()) {
            if (c instanceof JLabel) {
                c.setForeground(NAVY);
                c.setFont(new Font("SansSerif", Font.BOLD, 13));
            }
        }
        styleButton(btnConnect, BLUE);
        styleButton(btnRefresh, BLUE);
        styleButton(btnBook, GREEN);
        styleButton(btnCancel, RED);
        styleTable(tblSpaces);
        styleTable(tblBookings);
    }

    private void styleButton(JButton button, Color color) {
        button.setUI(new BasicButtonUI());
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void styleTable(JTable table) {
        table.setRowHeight(26);
        table.setSelectionBackground(LIGHT_BLUE);
        table.setSelectionForeground(NAVY);
        table.setGridColor(LIGHT_BLUE);
        table.getParent().setBackground(Color.WHITE);

        DefaultTableCellRenderer header = new DefaultTableCellRenderer();
        header.setBackground(NAVY);
        header.setForeground(Color.WHITE);
        header.setHorizontalAlignment(SwingConstants.CENTER);
        table.getTableHeader().setDefaultRenderer(header);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}