package com.mycompany.deskbooking.client;

import com.mycompany.deskbooking.server.BookingServer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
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
import javax.swing.SwingWorker;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

// The client window
public class MainFrame extends JFrame implements ActionListener {

    private static final Color NAVY = new Color(30, 41, 82);
    private static final Color LIGHT_BLUE = new Color(214, 224, 255);
    private static final Color BLUE = new Color(59, 91, 219);
    private static final Color GREEN = new Color(18, 150, 110);
    private static final Color RED = new Color(214, 64, 69);
    private static final Color BACKGROUND = new Color(240, 243, 250);

    private JTextField txtUser = new JTextField();
    private JButton btnConnect = new JButton("Connect");
    private JLabel lblStatus = new JLabel("Not connected");
    private JComboBox<String> cmbType = new JComboBox<>(new String[]{"ALL", "DESK", "POD"});
    private JButton btnRefresh = new JButton("Refresh");

    private DefaultTableModel unitsModel = createModel("ID", "Name", "Type", "Info");
    private JTable tblUnits = new JTable(unitsModel);

    private JLabel lblSelected = new JLabel("Selected: (click a unit)");
    private JTextField txtDate = new JTextField(LocalDate.now().toString());
    private JComboBox<String> cmbFrom = new JComboBox<>();
    private JComboBox<String> cmbTo = new JComboBox<>();
    private JTextField txtPeople = new JTextField("1");
    private JButton btnBook = new JButton("Book");

    private DefaultTableModel bookingsModel = createModel("No.", "Unit", "Date", "From", "To", "People", "Status");
    private JTable tblBookings = new JTable(bookingsModel);
    private JButton btnCheckIn = new JButton("Check in");
    private JButton btnCheckOut = new JButton("Check out");
    private JButton btnCancel = new JButton("Cancel booking");

    private int memberId = -1;
    private int selectedUnitId = -1;

    private final BookingClient client = new BookingClient();

    private final String host; // the computer where the server runs

    public MainFrame(String host) {
        super("Co-Working Space Booking");
        this.host = host;
        buildUI();
        setSessionControlsEnabled(false);
        // WindowAdapter: we only need windowClosing from the WindowListener methods
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                client.close();
            }
        });
    }

    // ---------- background work ----------

    // Generic interfaces: T is the type of the result
    private interface Work<T> {
        T run() throws Exception;
    }

    private interface OnDone<T> {
        void show(T result);
    }

    // What the window needs after talking to the server
    private static class ScreenData {
        int memberId;
        int bookingId;
        ArrayList<String[]> units;
        ArrayList<String[]> bookings;
    }

    // The network can be slow, so it must not run in the window thread (the window would freeze).
    // SwingWorker: doInBackground() runs in another thread,
    //              then done() runs in the window thread and can change the components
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
                    // getCause() is the real exception, for example TimeOverlapException
                    Throwable cause = ex.getCause();
                    showError(cause.getClass().getSimpleName(), cause.getMessage());
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        btnConnect.setEnabled(!busy);
        setSessionControlsEnabled(!busy && memberId != -1);
        setCursor(busy ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
    }

    private void setSessionControlsEnabled(boolean enabled) {
        btnRefresh.setEnabled(enabled);
        btnBook.setEnabled(enabled);
        btnCheckIn.setEnabled(enabled);
        btnCheckOut.setEnabled(enabled);
        btnCancel.setEnabled(enabled);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == btnConnect) {
            connect();
        } else if (e.getSource() == btnRefresh) {
            refresh();
        } else if (e.getSource() == btnBook) {
            book();
        } else if (e.getSource() == btnCheckIn) {
            checkIn();
        } else if (e.getSource() == btnCheckOut) {
            checkOut();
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
        memberId = -1;
        setSessionControlsEnabled(false);
        lblStatus.setText("Connecting...");
        String type = cmbType.getSelectedItem().toString();

        runInBackground(() -> {
            client.connect(host, BookingServer.PORT);
            ScreenData data = new ScreenData();
            data.memberId = client.login(userName);
            data.units = client.getUnits(type);
            data.bookings = client.getMyBookings();
            return data;
        }, data -> {
            memberId = data.memberId;
            setSessionControlsEnabled(true);
            lblStatus.setText("Connected as " + userName + " (ID: " + memberId + ")");
            fillUnits(data.units);
            fillBookings(data.bookings);
        });
    }

    private void refresh() {
        String type = cmbType.getSelectedItem().toString();
        runInBackground(() -> {
            ScreenData data = new ScreenData();
            data.units = client.getUnits(type);
            data.bookings = client.getMyBookings();
            return data;
        }, data -> {
            fillUnits(data.units);
            fillBookings(data.bookings);
        });
    }

    private void book() {
        if (selectedUnitId == -1) {
            showMessage("Click a unit first.");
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

        int people;
        try {
            people = Integer.parseInt(txtPeople.getText().trim());
        } catch (NumberFormatException ex) {
            showMessage("Write the number of people, for example 4");
            return;
        }

        int unitId = selectedUnitId;
        runInBackground(() -> {
            int bookingId = client.book(unitId, date, from, to, people);
            ScreenData data = new ScreenData();
            data.bookingId = bookingId;
            data.bookings = client.getMyBookings();
            return data;
        }, data -> {
            fillBookings(data.bookings);
            showMessage("Booked successfully. No. " + data.bookingId);
        });
    }

    // Returns the number of the selected booking, or -1 if nothing is selected
    private int getSelectedBooking() {
        int row = tblBookings.getSelectedRow();
        if (row < 0) {
            showMessage("Select a booking first.");
            return -1;
        }
        return Integer.parseInt(bookingsModel.getValueAt(row, 0).toString());
    }

    private void checkIn() {
        int bookingId = getSelectedBooking();
        if (bookingId == -1) {
            return;
        }
        runInBackground(() -> {
            client.checkIn(bookingId);
            return client.getMyBookings();
        }, bookings -> fillBookings(bookings));
    }

    private void checkOut() {
        int bookingId = getSelectedBooking();
        if (bookingId == -1) {
            return;
        }
        runInBackground(() -> {
            client.checkOut(bookingId);
            return client.getMyBookings();
        }, bookings -> fillBookings(bookings));
    }

    private void cancelBooking() {
        int bookingId = getSelectedBooking();
        if (bookingId == -1) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Cancel booking " + bookingId + "?", "Confirm",
                JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        runInBackground(() -> {
            client.cancel(bookingId);
            return client.getMyBookings();
        }, bookings -> fillBookings(bookings));
    }

    private void fillUnits(ArrayList<String[]> units) {
        unitsModel.setRowCount(0);
        for (String[] row : units) {
            unitsModel.addRow(row);
        }
        selectedUnitId = -1;
        lblSelected.setText("Selected: (click a unit)");
    }

    private void fillBookings(ArrayList<String[]> bookings) {
        bookingsModel.setRowCount(0);
        for (String[] row : bookings) {
            bookingsModel.addRow(row);
        }
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    // The title of the message is the name of the exception
    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
        // The connection was lost: go back to the first state
        if (memberId == -1 || !client.isConnected()) {
            memberId = -1;
            setSessionControlsEnabled(false);
            lblStatus.setText("Not connected");
        }
    }

    // ---------- design ----------

    private void buildUI() {
        JPanel panel = new JPanel(null);
        panel.setPreferredSize(new Dimension(744, 610));

        addHeader(panel);
        add(panel, new JLabel("User:"), 10, 80, 45, 25);
        add(panel, txtUser, 55, 80, 130, 25);
        add(panel, btnConnect, 195, 80, 100, 25);
        add(panel, lblStatus, 310, 80, 420, 25);

        add(panel, new JLabel("Type:"), 10, 115, 45, 25);
        add(panel, cmbType, 55, 115, 130, 25);
        add(panel, btnRefresh, 195, 115, 100, 25);

        add(panel, new JScrollPane(tblUnits), 10, 150, 440, 220);

        int[] widths = {40, 100, 70, 230};
        for (int i = 0; i < widths.length; i++) {
            tblUnits.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        tblUnits.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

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
        add(panel, new JLabel("People:"), 465, 290, 55, 25);
        add(panel, txtPeople, 520, 290, 210, 25);
        add(panel, btnBook, 520, 330, 210, 30);

        add(panel, new JLabel("My bookings"), 10, 380, 200, 25);
        add(panel, new JScrollPane(tblBookings), 10, 405, 720, 150);
        add(panel, btnCheckIn, 300, 565, 130, 30);
        add(panel, btnCheckOut, 440, 565, 130, 30);
        add(panel, btnCancel, 580, 565, 150, 30);
        tblBookings.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        btnConnect.addActionListener(this);
        btnRefresh.addActionListener(this);
        btnBook.addActionListener(this);
        btnCheckIn.addActionListener(this);
        btnCheckOut.addActionListener(this);
        btnCancel.addActionListener(this);

        tblUnits.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) {
                return;
            }
            int row = tblUnits.getSelectedRow();
            if (row >= 0) {
                selectedUnitId = Integer.parseInt(unitsModel.getValueAt(row, 0).toString());
                lblSelected.setText("Selected: " + unitsModel.getValueAt(row, 1));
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

        JLabel subtitle = new JLabel("Book your desk or meeting pod");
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
        styleButton(btnCheckIn, GREEN);
        styleButton(btnCheckOut, BLUE);
        styleButton(btnCancel, RED);
        styleTable(tblUnits);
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
}
