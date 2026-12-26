import javax.swing.SwingUtilities;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.sql.*;

/**
 * Shared data store linking all hotel GUI screens. Data is saved in MySQL through JDBC.
 */
public final class HotelData {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public static final class Room {
        private final String roomNo;
        private String roomType;
        private String floor;
        private String capacity;
        private double tariff;
        private String amenities;
        private String status; // "Available" or "Occupied"

        public Room(String roomNo, String roomType, String floor, String capacity,
                    double tariff, String amenities, String status) {
            this.roomNo = roomNo;
            this.roomType = roomType;
            this.floor = floor;
            this.capacity = capacity;
            this.tariff = tariff;
            this.amenities = amenities;
            this.status = status;
        }

        public String getRoomNo() { return roomNo; }
        public String getRoomType() { return roomType; }
        public void setRoomType(String roomType) { this.roomType = roomType; }
        public String getFloor() { return floor; }
        public void setFloor(String floor) { this.floor = floor; }
        public String getCapacity() { return capacity; }
        public void setCapacity(String capacity) { this.capacity = capacity; }
        public double getTariff() { return tariff; }
        public void setTariff(double tariff) { this.tariff = tariff; }
        public String getAmenities() { return amenities; }
        public void setAmenities(String amenities) { this.amenities = amenities; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    public static final class Guest {
        private final String name;
        private final String email;
        private final String phone;
        private final String idProofType;
        private final String guestCount;
        private final String idFileName;

        public Guest(String name, String email, String phone, String idProofType,
                     String guestCount, String idFileName) {
            this.name = name;
            this.email = email;
            this.phone = phone;
            this.idProofType = idProofType;
            this.guestCount = guestCount;
            this.idFileName = idFileName;
        }

        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getPhone() { return phone; }
        public String getIdProofType() { return idProofType; }
        public String getGuestCount() { return guestCount; }
        public String getIdFileName() { return idFileName; }
    }

    public static final class Booking {
        private final int bookingId;
        private final String guestName;
        private final String roomNo;
        private final String roomType;
        private final String checkIn;
        private final String checkOut;
        private final long nights;
        private final double totalBill;
        private String status; // "Checked-In" or "Checked-Out"

        public Booking(int bookingId, String guestName, String roomNo, String roomType, String checkIn,
                       String checkOut, long nights, double totalBill, String status) {
            this.bookingId = bookingId;
            this.guestName = guestName;
            this.roomNo = roomNo;
            this.roomType = roomType;
            this.checkIn = checkIn;
            this.checkOut = checkOut;
            this.nights = nights;
            this.totalBill = totalBill;
            this.status = status;
        }
        public int getBookingId() { return bookingId; }
        public String getGuestName() { return guestName; }
        public String getRoomNo() { return roomNo; }
        public String getRoomType() { return roomType; }
        public String getCheckIn() { return checkIn; }
        public String getCheckOut() { return checkOut; }
        public long getNights() { return nights; }
        public double getTotalBill() { return totalBill; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    private static final List<Room> ROOMS = new ArrayList<>();
    private static final List<Guest> GUESTS = new ArrayList<>();
    private static final List<Booking> BOOKINGS = new ArrayList<>();
    private static final List<Runnable> LISTENERS = new ArrayList<>();

    static {
        loadRooms();
        loadGuests();
        loadBookings();
    }

    private HotelData() {
    }


    private static void loadRooms() {
        try {
            Connection con = DBConnection.getConnection();
            Statement stmt = con.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT * FROM room");
            while (rs.next()) {
                ROOMS.add(new Room(
                        rs.getString("room_no"),
                        rs.getString("room_type"),
                        rs.getString("floor"),
                        rs.getString("capacity"),
                        rs.getDouble("tariff"),
                        rs.getString("amenities"),
                        rs.getString("status")));
            }
            con.close();
        } catch (SQLException ex) {
            System.out.println(ex);
        }
    }

    private static void loadGuests() {
        try {
            Connection con = DBConnection.getConnection();
            Statement stmt = con.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT * FROM guest");
            while (rs.next()) {
                GUESTS.add(new Guest(
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("id_proof_type"),
                        rs.getString("guest_count"),
                        rs.getString("id_file_name")));
            }
            con.close();
        } catch (SQLException ex) {
            System.out.println(ex);
        }
    }

    private static void loadBookings() {
        try {
            Connection con = DBConnection.getConnection();
            Statement stmt = con.createStatement();
            ResultSet rs = stmt.executeQuery(
                    "SELECT b.booking_id, g.name, b.room_no, r.room_type, "
                    + "b.check_in, b.check_out, b.total_bill, b.status "
                    + "FROM booking b "
                    + "JOIN guest g ON b.guest_id = g.guest_id "
                    + "JOIN room r ON b.room_no = r.room_no "
                    + "ORDER BY b.booking_id DESC");
            while (rs.next()) {
                String in = rs.getDate("check_in").toLocalDate().format(DATE_FMT);
                String out = rs.getDate("check_out").toLocalDate().format(DATE_FMT);
                BOOKINGS.add(new Booking(
                        rs.getInt("booking_id"),
                        rs.getString("name"),
                        rs.getString("room_no"),
                        rs.getString("room_type"),
                        in, out,
                        calculateNights(in, out),
                        rs.getDouble("total_bill"),
                        rs.getString("status")));
            }
            con.close();
        } catch (SQLException ex) {
            System.out.println(ex);
        }
    }

    public static synchronized void addListener(Runnable listener) {
        if (listener != null && !LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    public static synchronized void removeListener(Runnable listener) {
        LISTENERS.remove(listener);
    }

    private static void notifyListeners() {
        List<Runnable> snapshot;
        synchronized (HotelData.class) {
            snapshot = new ArrayList<>(LISTENERS);
        }
        Runnable fire = () -> {
            for (Runnable r : snapshot) {
                r.run();
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            fire.run();
        } else {
            SwingUtilities.invokeLater(fire);
        }
    }

    public static synchronized List<Room> getRooms() {
        return Collections.unmodifiableList(new ArrayList<>(ROOMS));
    }

    public static synchronized List<Guest> getGuests() {
        return Collections.unmodifiableList(new ArrayList<>(GUESTS));
    }

    public static synchronized List<Booking> getBookings() {
        return Collections.unmodifiableList(new ArrayList<>(BOOKINGS));
    }

    public static synchronized List<Booking> getActiveBookings() {
        List<Booking> active = new ArrayList<>();
        for (Booking b : BOOKINGS) {
            if ("Checked-In".equals(b.getStatus())) {
                active.add(b);
            }
        }
        return active;
    }

    public static synchronized int getTotalRooms() {
        return ROOMS.size();
    }

    public static synchronized int getAvailableRooms() {
        int count = 0;
        for (Room r : ROOMS) {
            if ("Available".equalsIgnoreCase(r.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public static synchronized int getOccupiedRooms() {
        int count = 0;
        for (Room r : ROOMS) {
            if ("Occupied".equalsIgnoreCase(r.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public static synchronized int getCheckOutsCount() {
        int count = 0;
        for (Booking b : BOOKINGS) {
            if ("Checked-Out".equalsIgnoreCase(b.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public static synchronized Room findRoom(String roomNo) {
        if (roomNo == null) return null;
        String needle = roomNo.trim();
        for (Room r : ROOMS) {
            if (r.getRoomNo().equalsIgnoreCase(needle)) {
                return r;
            }
        }
        return null;
    }

    public static synchronized String findFirstAvailableRoomNo(String roomType) {
        for (Room r : ROOMS) {
            if ("Available".equalsIgnoreCase(r.getStatus())
                    && (roomType == null || r.getRoomType().equalsIgnoreCase(roomType))) {
                return r.getRoomNo();
            }
        }
        return "";
    }

    public static synchronized List<String> getAvailableRoomNumbers(String roomType) {
        List<String> list = new ArrayList<>();
        for (Room r : ROOMS) {
            if ("Available".equalsIgnoreCase(r.getStatus())
                    && (roomType == null || r.getRoomType().equalsIgnoreCase(roomType))) {
                list.add(r.getRoomNo());
            }
        }
        return list;
    }

    public static synchronized boolean addRoom(Room room) {
        if (findRoom(room.getRoomNo()) != null) {
            return false;
        }
        try {
            Connection con = DBConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO room VALUES (?, ?, ?, ?, ?, ?, ?)");
            ps.setString(1, room.getRoomNo());
            ps.setString(2, room.getRoomType());
            ps.setString(3, room.getFloor());
            ps.setString(4, room.getCapacity());
            ps.setDouble(5, room.getTariff());
            ps.setString(6, room.getAmenities());
            ps.setString(7, room.getStatus());
            ps.executeUpdate();
            con.close();
        } catch (SQLException ex) {
            System.out.println(ex);
            return false;
        }
        ROOMS.add(room);
        notifyListeners();
        return true;
    }

    public static synchronized boolean updateRoom(String roomNo, String roomType, String floor,
                                                String capacity, double tariff, String amenities) {
        Room existing = findRoom(roomNo);
        if (existing == null) {
            return false;
        }
        try {
            Connection con = DBConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(
                    "UPDATE room SET room_type=?, floor=?, capacity=?, tariff=?, amenities=? WHERE room_no=?");
            ps.setString(1, roomType);
            ps.setString(2, floor);
            ps.setString(3, capacity);
            ps.setDouble(4, tariff);
            ps.setString(5, amenities);
            ps.setString(6, existing.getRoomNo());
            ps.executeUpdate();
            con.close();
        } catch (SQLException ex) {
            System.out.println(ex);
            return false;
        }
        existing.setRoomType(roomType);
        existing.setFloor(floor);
        existing.setCapacity(capacity);
        existing.setTariff(tariff);
        existing.setAmenities(amenities);
        notifyListeners();
        return true;
    }

    public static synchronized boolean registerGuest(Guest guest) {
        for (Guest g : GUESTS) {
            if (g.getName().equalsIgnoreCase(guest.getName().trim())) {
                return false;
            }
        }
        try {
            Connection con = DBConnection.getConnection();
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO guest (name, email, phone, id_proof_type, guest_count, id_file_name) VALUES (?, ?, ?, ?, ?, ?)");
            ps.setString(1, guest.getName());
            ps.setString(2, guest.getEmail());
            ps.setString(3, guest.getPhone());
            ps.setString(4, guest.getIdProofType());
            ps.setString(5, guest.getGuestCount());
            ps.setString(6, guest.getIdFileName());
            ps.executeUpdate();
            con.close();
        } catch (SQLException ex) {
            System.out.println(ex);
            return false;
        }
        GUESTS.add(guest);
        notifyListeners();
        return true;
    }

    public static synchronized List<String> getGuestNames() {
        List<String> names = new ArrayList<>();
        for (Guest g : GUESTS) {
            names.add(g.getName());
        }
        return names;
    }

    public static synchronized List<String> getRoomTypes() {
        List<String> types = new ArrayList<>();
        types.add("Deluxe Suite");
        types.add("Executive Room");
        types.add("Family Suite");
        types.add("Standard Room");
        for (Room r : ROOMS) {
            if (!types.contains(r.getRoomType())) {
                types.add(r.getRoomType());
            }
        }
        return types;
    }

    public static double defaultTariffForType(String roomType) {
        if (roomType == null) return 3000;
        switch (roomType) {
            case "Deluxe Suite": return 4200;
            case "Executive Room": return 3500;
            case "Family Suite": return 4200;
            case "Standard Room": return 2500;
            default: return 3000;
        }
    }

    /**
     * Parses dd-MM-yyyy dates and returns night count, or -1 if invalid / checkOut <= checkIn.
     */
    public static long calculateNights(String checkInStr, String checkOutStr) {
        try {
            LocalDate inDate = LocalDate.parse(checkInStr.trim(), DATE_FMT);
            LocalDate outDate = LocalDate.parse(checkOutStr.trim(), DATE_FMT);
            long days = ChronoUnit.DAYS.between(inDate, outDate);
            return days > 0 ? days : -1;
        } catch (DateTimeParseException ex) {
            return -1;
        }
    }

    /**
     * Reserves a room and saves the booking in MySQL. Returns null on success, or an error message if blocked.
     */
    public static synchronized String reserveRoom(String guestName, String roomType,
                                                  String checkIn, String checkOut, String roomNo) {
        String cleanRoomNo = roomNo.trim().toUpperCase();
        long nights = calculateNights(checkIn, checkOut);
        if (nights <= 0) {
            return "Please enter valid dates in dd-MM-yyyy format (Check-Out must be after Check-In).";
        }

        // Is another guest in this room?
        Booking oldBooking = findActiveBookingForRoom(cleanRoomNo);
        if (oldBooking != null && !oldBooking.getGuestName().equalsIgnoreCase(guestName)) {
            return "Room " + cleanRoomNo + " is currently occupied by " + oldBooking.getGuestName()
                    + ". Choose an available room or check out the current guest first.";
        }

        // A new room number is added to the room table first
        if (findRoom(cleanRoomNo) == null) {
            addRoom(new Room(cleanRoomNo, roomType, "1st Floor", "2 Guests",
                    defaultTariffForType(roomType), "Wi-Fi, AC", "Available"));
        }
        Room room = findRoom(cleanRoomNo);
        if (room == null) {
            return "Room " + cleanRoomNo + " could not be saved.";
        }

        double totalBill = nights * room.getTariff();
        int newId;

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false); // save all the queries together, or none

            // 1. Find the guest's id
            PreparedStatement ps = con.prepareStatement("SELECT guest_id FROM guest WHERE name=?");
            ps.setString(1, guestName);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                return "Guest " + guestName + " was not found.";
            }
            int guestId = rs.getInt("guest_id");

            // 2. Same guest booking the same room again: remove the old booking
            if (oldBooking != null) {
                ps = con.prepareStatement("DELETE FROM booking WHERE booking_id=?");
                ps.setInt(1, oldBooking.getBookingId());
                ps.executeUpdate();
            }

            // 3. Save the new booking
            ps = con.prepareStatement(
                    "INSERT INTO booking (guest_id, room_no, check_in, check_out, total_bill, status) "
                    + "VALUES (?, ?, ?, ?, ?, 'Checked-In')", Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, guestId);
            ps.setString(2, room.getRoomNo());
            ps.setDate(3, Date.valueOf(LocalDate.parse(checkIn.trim(), DATE_FMT)));
            ps.setDate(4, Date.valueOf(LocalDate.parse(checkOut.trim(), DATE_FMT)));
            ps.setDouble(5, totalBill);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            keys.next();
            newId = keys.getInt(1);

            // 4. Mark the room Occupied
            ps = con.prepareStatement("UPDATE room SET status='Occupied' WHERE room_no=?");
            ps.setString(1, room.getRoomNo());
            ps.executeUpdate();

            con.commit();
        } catch (SQLException ex) {
            System.out.println(ex);
            return "Database error: " + ex.getMessage();
        }

        if (oldBooking != null) {
            BOOKINGS.remove(oldBooking);
        }
        room.setStatus("Occupied");
        BOOKINGS.add(0, new Booking(newId, guestName, room.getRoomNo(), room.getRoomType(),
                checkIn.trim(), checkOut.trim(), nights, totalBill, "Checked-In"));
        notifyListeners();
        return null;
    }

    private static Booking findActiveBookingForRoom(String roomNo) {
        for (Booking b : BOOKINGS) {
            if ("Checked-In".equalsIgnoreCase(b.getStatus())
                    && b.getRoomNo().equalsIgnoreCase(roomNo)) {
                return b;
            }
        }
        return null;
    }

    public static synchronized boolean checkOutBooking(String guestName, String roomNo) {
        for (Booking b : BOOKINGS) {
            if ("Checked-In".equalsIgnoreCase(b.getStatus())
                    && b.getGuestName().equalsIgnoreCase(guestName)
                    && b.getRoomNo().equalsIgnoreCase(roomNo)) {

                try (Connection con = DBConnection.getConnection()) {
                    con.setAutoCommit(false);

                    PreparedStatement ps = con.prepareStatement(
                            "UPDATE booking SET status='Checked-Out' WHERE booking_id=?");
                    ps.setInt(1, b.getBookingId());
                    ps.executeUpdate();

                    ps = con.prepareStatement(
                            "UPDATE room SET status='Available' WHERE room_no=?");
                    ps.setString(1, b.getRoomNo());
                    ps.executeUpdate();

                    con.commit();
                } catch (SQLException ex) {
                    System.out.println(ex);
                    return false;
                }

                b.setStatus("Checked-Out");
                Room room = findRoom(roomNo);
                if (room != null) {
                    room.setStatus("Available");
                }
                notifyListeners();
                return true;
            }
        }
        return false;
    }

    public static synchronized Booking findBooking(int bookingId) {
        for (Booking b : BOOKINGS) {
            if (b.getBookingId() == bookingId) {
                return b;
            }
        }
        return null;
    }

    // Returns null on success, or an error message
    public static synchronized String checkInBooking(int bookingId) {
        Booking b = findBooking(bookingId);
        if (b == null) {
            return "Booking not found.";
        }
        if ("Checked-In".equalsIgnoreCase(b.getStatus())) {
            return b.getGuestName() + " is already checked in.";
        }
        if (findActiveBookingForRoom(b.getRoomNo()) != null) {
            return "Room " + b.getRoomNo() + " is occupied by another guest.";
        }

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            PreparedStatement ps = con.prepareStatement(
                    "UPDATE booking SET status='Checked-In' WHERE booking_id=?");
            ps.setInt(1, bookingId);
            ps.executeUpdate();

            ps = con.prepareStatement("UPDATE room SET status='Occupied' WHERE room_no=?");
            ps.setString(1, b.getRoomNo());
            ps.executeUpdate();

            con.commit();
        } catch (SQLException ex) {
            System.out.println(ex);
            return "Database error: " + ex.getMessage();
        }

        b.setStatus("Checked-In");
        Room room = findRoom(b.getRoomNo());
        if (room != null) {
            room.setStatus("Occupied");
        }
        notifyListeners();
        return null;
    }

    // Returns null on success, or an error message
    public static synchronized String extendBooking(int bookingId, String newCheckOut) {
        Booking b = findBooking(bookingId);
        if (b == null) {
            return "Booking not found.";
        }
        if (!"Checked-In".equalsIgnoreCase(b.getStatus())) {
            return "Only a checked-in guest can extend the stay.";
        }
        if (calculateNights(b.getCheckOut(), newCheckOut) <= 0) {
            return "Enter a date after " + b.getCheckOut() + " in dd-MM-yyyy format.";
        }

        long nights = calculateNights(b.getCheckIn(), newCheckOut);
        double rate = b.getTotalBill() / b.getNights();
        double newBill = nights * rate;

        try (Connection con = DBConnection.getConnection()) {
            PreparedStatement ps = con.prepareStatement(
                    "UPDATE booking SET check_out=?, total_bill=? WHERE booking_id=?");
            ps.setDate(1, Date.valueOf(LocalDate.parse(newCheckOut.trim(), DATE_FMT)));
            ps.setDouble(2, newBill);
            ps.setInt(3, bookingId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            System.out.println(ex);
            return "Database error: " + ex.getMessage();
        }

        BOOKINGS.set(BOOKINGS.indexOf(b), new Booking(bookingId, b.getGuestName(), b.getRoomNo(),
                b.getRoomType(), b.getCheckIn(), newCheckOut.trim(), nights, newBill, b.getStatus()));
        notifyListeners();
        return null;
    }

    public static String formatRupees(double amount) {
        long rounded = Math.round(amount);
        return String.format("%,d", rounded);
    }
}
