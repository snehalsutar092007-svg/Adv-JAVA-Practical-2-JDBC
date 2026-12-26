import javax.swing.*;
import java.awt.*;

public class GuestBookings extends JFrame {
    JTextField bookingId;
    JLabel roomTypeValue, guestValue, roomNoValue, statusValue;
    private int currentId = -1; // the booking found by Search

    public GuestBookings() {
        setTitle("Guest Bookings");
        setSize(620, 370);
        setLocationRelativeTo(null);
        setLayout(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        getContentPane().setBackground(Color.WHITE);

        JLabel header = new JLabel("   Guest Bookings");
        header.setBounds(10, 10, 585, 35);
        header.setOpaque(true);
        header.setBackground(new Color(30, 65, 180));
        header.setForeground(Color.WHITE);
        header.setFont(new Font("Arial", Font.BOLD, 18));
        add(header);

        addLabel("Booking ID:", 65);
        bookingId = new JTextField();
        bookingId.setBounds(150, 65, 260, 28);
        add(bookingId);

        JButton searchButton = addButton("Search", 430, 65, 160, 28, new Color(35, 95, 220));
        searchButton.addActionListener(e -> handleSearch());

        addLabel("Room Type:", 110);
        addLabel("Guest:", 145);
        addLabel("Room No.:", 180);
        addLabel("Status:", 215);

        roomTypeValue = addValue(110);
        guestValue = addValue(145);
        roomNoValue = addValue(180);
        statusValue = addValue(215);

        // Blue tick box on the right
        JLabel tick = new JLabel("\u2714", JLabel.CENTER);
        tick.setBounds(455, 115, 110, 110);
        tick.setOpaque(true);
        tick.setBackground(new Color(35, 95, 220));
        tick.setForeground(Color.WHITE);
        tick.setFont(new Font("SansSerif", Font.BOLD, 60));
        add(tick);

        JButton checkInButton = addButton("Check-In", 20, 270, 180, 38, new Color(22, 163, 74));
        JButton extendButton = addButton("Extend Stay", 213, 270, 180, 38, new Color(234, 88, 12));
        JButton checkOutButton = addButton("Check-Out", 406, 270, 180, 38, new Color(220, 40, 40));

        checkInButton.addActionListener(e -> handleCheckIn());
        extendButton.addActionListener(e -> handleExtendStay());
        checkOutButton.addActionListener(e -> handleCheckOut());

        setVisible(true);
    }

    private void addLabel(String text, int y) {
        JLabel label = new JLabel(text);
        label.setBounds(25, y, 120, 28);
        add(label);
    }

    private JLabel addValue(int y) {
        JLabel label = new JLabel("-");
        label.setBounds(150, y, 260, 28);
        add(label);
        return label;
    }

    private JButton addButton(String text, int x, int y, int w, int h, Color color) {
        JButton button = new JButton(text);
        button.setBounds(x, y, w, h);
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        add(button);
        return button;
    }
    private void handleSearch() {
        String text = bookingId.getText().trim().toUpperCase().replace("BKG-", "");
        int id;
        try {
            id = Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a Booking ID like BKG-501");
            return;
        }

        for (HotelData.Booking b : HotelData.getBookings()) {
            if (b.getBookingId() == id) {
                roomTypeValue.setText(b.getRoomType());
                guestValue.setText(b.getGuestName());
                roomNoValue.setText(b.getRoomNo());
                statusValue.setText(b.getStatus());
                currentId = id;
                return;
            }
        }

        currentId = -1;
        roomTypeValue.setText("-");
        guestValue.setText("-");
        roomNoValue.setText("-");
        statusValue.setText("-");
        JOptionPane.showMessageDialog(this, "Booking not found");
    }

    // Gets the booking shown on the form, or shows a message if there is none
    private HotelData.Booking getCurrentBooking() {
        HotelData.Booking b = HotelData.findBooking(currentId);
        if (b == null) {
            JOptionPane.showMessageDialog(this, "Search for a booking first");
        }
        return b;
    }

    private void handleCheckIn() {
        HotelData.Booking b = getCurrentBooking();
        if (b == null) {
            return;
        }
        String error = HotelData.checkInBooking(currentId);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error);
            return;
        }
        statusValue.setText("Checked-In");
        JOptionPane.showMessageDialog(this, b.getGuestName() + " checked in to " + b.getRoomNo());
    }

    private void handleExtendStay() {
        HotelData.Booking b = getCurrentBooking();
        if (b == null) {
            return;
        }
        String newDate = JOptionPane.showInputDialog(this,
                "Current check-out: " + b.getCheckOut() + "\nNew check-out (dd-MM-yyyy):");
        if (newDate == null) {
            return; // Cancel was clicked
        }
        String error = HotelData.extendBooking(currentId, newDate);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error);
            return;
        }
        HotelData.Booking updated = HotelData.findBooking(currentId);
        JOptionPane.showMessageDialog(this, "Stay extended to " + updated.getCheckOut()
                + "\nNew bill: Rs. " + HotelData.formatRupees(updated.getTotalBill()));
    }

    private void handleCheckOut() {
        HotelData.Booking b = getCurrentBooking();
        if (b == null) {
            return;
        }
        if (!"Checked-In".equalsIgnoreCase(b.getStatus())) {
            JOptionPane.showMessageDialog(this, b.getGuestName() + " is already checked out.");
            return;
        }
        if (HotelData.checkOutBooking(b.getGuestName(), b.getRoomNo())) {
            statusValue.setText("Checked-Out");
            JOptionPane.showMessageDialog(this, b.getGuestName() + " checked out from " + b.getRoomNo());
        } else {
            JOptionPane.showMessageDialog(this, "Check-out failed. See the console.");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(GuestBookings::new);
    }
}