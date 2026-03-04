import java.net.*;
import java.io.*;
import java.util.*;

public class AppointmentServer {

    // File where appointments are saved
    static final String FILE = "appointments.txt";
    // Port the server listens on
    static final int PORT = 55555;

    public static void main(String[] args) {
        try {
            ServerSocket serverSocket = new ServerSocket(PORT);

            // Keep accepting new connections forever
            while (true) {
                Socket client = serverSocket.accept();
                // Each client gets their own thread for multi-user support
                Thread t = new Thread(() -> {
                    try {
                        handleClient(client);
                    } catch (Exception e) {
                        // Client disconnected
                    }
                });
                t.start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ─────────────────────────────────────────
    // Handle one connected client
    // ─────────────────────────────────────────
    static void handleClient(Socket socket) throws Exception {
        InputStream in = socket.getInputStream();
        PrintStream out = new PrintStream(
            socket.getOutputStream(), true, "UTF-8"
        );

        // Send Telnet options to disable echo on client side
        // so our server controls all echoing
        out.write(new byte[]{
            (byte)255, (byte)251, (byte)1,  // WILL ECHO
            (byte)255, (byte)251, (byte)3,  // WILL SUPPRESS GO AHEAD
            (byte)255, (byte)253, (byte)3   // DO SUPPRESS GO AHEAD
        });
        out.flush();

        clearScreen(out);
        showWelcome(out);

        boolean running = true;
        while (running) {
            showMenu(out);
            String choice = readLine(in, out);

            switch (choice.trim()) {
                case "1": addAppointment(in, out);    break;
                case "2": listAppointments(out);       break;
                case "3": searchAppointments(in, out); break;
                case "4": deleteAppointment(in, out);  break;
                case "5":
                    moveCursor(out, 20, 1);
                    out.println("\r\nGoodbye!\r\n");
                    socket.close();
                    running = false;
                    break;
                default:
                    moveCursor(out, 18, 1);
                    out.print("\r\nInvalid option. Press Enter to try again.");
                    readLine(in, out);
                    break;
            }
        }
    }

    // ─────────────────────────────────────────
    // Welcome screen
    // ─────────────────────────────────────────
    static void showWelcome(PrintStream out) throws Exception {
        clearScreen(out);
        moveCursor(out, 2, 20);
        out.print(BOLD + "╔══════════════════════════════════╗" + RESET);
        moveCursor(out, 3, 20);
        out.print(BOLD + "║     APPOINTMENT MANAGER v1.0     ║" + RESET);
        moveCursor(out, 4, 20);
        out.print(BOLD + "╚══════════════════════════════════╝" + RESET);
        moveCursor(out, 6, 20);
        out.print("Welcome! Please choose an option below.");
        out.flush();
    }

    // ─────────────────────────────────────────
    // Main menu
    // ─────────────────────────────────────────
    static void showMenu(PrintStream out) throws Exception {
        moveCursor(out, 9, 20);
        out.print(CYAN + "┌─────────────────────────┐" + RESET);
        moveCursor(out, 10, 20);
        out.print(CYAN + "│  1. Add Appointment     │" + RESET);
        moveCursor(out, 11, 20);
        out.print(CYAN + "│  2. List All            │" + RESET);
        moveCursor(out, 12, 20);
        out.print(CYAN + "│  3. Search              │" + RESET);
        moveCursor(out, 13, 20);
        out.print(CYAN + "│  4. Delete              │" + RESET);
        moveCursor(out, 14, 20);
        out.print(CYAN + "│  5. Exit                │" + RESET);
        moveCursor(out, 15, 20);
        out.print(CYAN + "└─────────────────────────┘" + RESET);
        moveCursor(out, 17, 20);
        out.print(YELLOW + "Choice: " + RESET);
        out.flush();
    }

    // ─────────────────────────────────────────
    // Add a new appointment
    // ─────────────────────────────────────────
    static void addAppointment(InputStream in, PrintStream out)
            throws Exception {
        clearScreen(out);
        moveCursor(out, 2, 5);
        out.print(BOLD + "── Add New Appointment ──" + RESET);

        moveCursor(out, 4, 5);
        out.print("Date (dd/mm/yyyy): ");
        out.flush();
        String date = readLine(in, out);

        moveCursor(out, 5, 5);
        out.print("Time (hh:mm):      ");
        out.flush();
        String time = readLine(in, out);

        moveCursor(out, 6, 5);
        out.print("Person:            ");
        out.flush();
        String person = readLine(in, out);

        moveCursor(out, 7, 5);
        out.print("Description:       ");
        out.flush();
        String desc = readLine(in, out);

        // Save to file
        String entry = date + "|" + time + "|" + person + "|" + desc;
        saveAppointment(entry);

        moveCursor(out, 9, 5);
        out.print(GREEN + "Appointment saved! Press Enter to continue." + RESET);
        out.flush();
        readLine(in, out);
    }

    // ─────────────────────────────────────────
    // List all appointments
    // ─────────────────────────────────────────
    static void listAppointments(PrintStream out) throws Exception {
        clearScreen(out);
        moveCursor(out, 2, 5);
        out.print(BOLD + "── All Appointments ──" + RESET);

        List<String> appointments = loadAppointments();

        if (appointments.isEmpty()) {
            moveCursor(out, 4, 5);
            out.print(YELLOW + "No appointments found." + RESET);
        } else {
            int row = 4;
            for (int i = 0; i < appointments.size(); i++) {
                String[] parts = appointments.get(i).split("\\|");
                if (parts.length < 4) continue;
                moveCursor(out, row, 5);
                out.print(GREEN + (i + 1) + ". " + RESET
                    + parts[0] + " at " + parts[1]
                    + " with " + parts[2]
                    + " — " + parts[3]);
                row++;
            }
        }

        moveCursor(out, 22, 5);
        out.print("\r\nPress Enter to continue.");
        out.flush();

        // Wait for enter but no need to echo here
        waitForEnter(out);
    }

    // ─────────────────────────────────────────
    // Search appointments by name or date
    // ─────────────────────────────────────────
    static void searchAppointments(InputStream in, PrintStream out)
            throws Exception {
        clearScreen(out);
        moveCursor(out, 2, 5);
        out.print(BOLD + "── Search Appointments ──" + RESET);
        moveCursor(out, 4, 5);
        out.print("Enter name or date to search: ");
        out.flush();
        String query = readLine(in, out).toLowerCase();

        List<String> appointments = loadAppointments();
        List<String> results = new ArrayList<>();

        for (String a : appointments) {
            if (a.toLowerCase().contains(query)) {
                results.add(a);
            }
        }

        if (results.isEmpty()) {
            moveCursor(out, 6, 5);
            out.print(YELLOW + "No matching appointments found." + RESET);
        } else {
            int row = 6;
            for (int i = 0; i < results.size(); i++) {
                String[] parts = results.get(i).split("\\|");
                if (parts.length < 4) continue;
                moveCursor(out, row, 5);
                out.print(GREEN + (i + 1) + ". " + RESET
                    + parts[0] + " at " + parts[1]
                    + " with " + parts[2]
                    + " — " + parts[3]);
                row++;
            }
        }

        moveCursor(out, 22, 5);
        out.print("\r\nPress Enter to continue.");
        out.flush();
        waitForEnter(out);
    }

    // ─────────────────────────────────────────
    // Delete an appointment
    // ─────────────────────────────────────────
    static void deleteAppointment(InputStream in, PrintStream out)
            throws Exception {
        clearScreen(out);
        moveCursor(out, 2, 5);
        out.print(BOLD + "── Delete Appointment ──" + RESET);

        List<String> appointments = loadAppointments();

        if (appointments.isEmpty()) {
            moveCursor(out, 4, 5);
            out.print(YELLOW + "No appointments to delete." + RESET);
            moveCursor(out, 6, 5);
            out.print("\r\nPress Enter to continue.");
            out.flush();
            waitForEnter(out);
            return;
        }

        // Show all appointments numbered
        int row = 4;
        for (int i = 0; i < appointments.size(); i++) {
            String[] parts = appointments.get(i).split("\\|");
            if (parts.length < 4) continue;
            moveCursor(out, row, 5);
            out.print(GREEN + (i + 1) + ". " + RESET
                + parts[0] + " at " + parts[1]
                + " with " + parts[2]
                + " — " + parts[3]);
            row++;
        }

        moveCursor(out, row + 2, 5);
        out.print("Enter number to delete (0 to cancel): ");
        out.flush();
        String input = readLine(in, out);

        try {
            int index = Integer.parseInt(input.trim()) - 1;
            if (index >= 0 && index < appointments.size()) {
                appointments.remove(index);
                saveAllAppointments(appointments);
                moveCursor(out, row + 4, 5);
                out.print(GREEN + "Appointment deleted." + RESET);
            } else if (index == -1) {
                // cancelled
            } else {
                moveCursor(out, row + 4, 5);
                out.print(YELLOW + "Invalid number." + RESET);
            }
        } catch (NumberFormatException e) {
            moveCursor(out, row + 4, 5);
            out.print(YELLOW + "Invalid input." + RESET);
        }

        moveCursor(out, row + 6, 5);
        out.print("\r\nPress Enter to continue.");
        out.flush();
        waitForEnter(out);
    }

    // ─────────────────────────────────────────
    // Read a line of input character by character
    // and echo each character back to the client
    // ─────────────────────────────────────────
    static String readLine(InputStream in, PrintStream out)
            throws Exception {
        StringBuilder sb = new StringBuilder();

        while (true) {
            int ch = in.read();
            if (ch == -1) break;

            // Skip Telnet negotiation bytes
            if (ch == 255) {
                in.read(); // command
                in.read(); // option
                continue;
            }

            // Enter key
            if (ch == 13) {
                in.read(); // consume the \n that follows
                out.print("\r\n");
                out.flush();
                break;
            }

            // Backspace
            if (ch == 8 || ch == 127) {
                if (sb.length() > 0) {
                    sb.deleteCharAt(sb.length() - 1);
                    out.print("\b \b");
                    out.flush();
                }
                continue;
            }

            // Normal character - echo it back
            out.write(ch);
            out.flush();
            sb.append((char) ch);
        }

        return sb.toString().trim();
    }

    // Wait for enter key without echoing
    static void waitForEnter(PrintStream out) throws Exception {
        // Just a small pause so user can read
        Thread.sleep(200);
    }

    // ─────────────────────────────────────────
    // File operations
    // ─────────────────────────────────────────
    static synchronized void saveAppointment(String entry)
            throws Exception {
        FileWriter fw = new FileWriter(FILE, true);
        fw.write(entry + "\n");
        fw.close();
    }

    static synchronized void saveAllAppointments(List<String> list)
            throws Exception {
        FileWriter fw = new FileWriter(FILE, false);
        for (String s : list) {
            fw.write(s + "\n");
        }
        fw.close();
    }

    static synchronized List<String> loadAppointments()
            throws Exception {
        List<String> list = new ArrayList<>();
        File f = new File(FILE);
        if (!f.exists()) return list;

        BufferedReader br = new BufferedReader(new FileReader(f));
        String line;
        while ((line = br.readLine()) != null) {
            if (!line.trim().isEmpty()) {
                list.add(line);
            }
        }
        br.close();
        return list;
    }

    // ─────────────────────────────────────────
    // ANSI helper methods
    // ─────────────────────────────────────────
    static final String RESET  = "\u001B[0m";
    static final String BOLD   = "\u001B[1m";
    static final String GREEN  = "\u001B[32m";
    static final String YELLOW = "\u001B[33m";
    static final String CYAN   = "\u001B[36m";

    static void clearScreen(PrintStream out) throws Exception {
        out.write(27);
        out.print("[2J");
        out.write(27);
        out.print("[H");
        out.flush();
    }

    static void moveCursor(PrintStream out, int row, int col)
            throws Exception {
        out.write(27);
        out.print("[" + row + ";" + col + "H");
        out.flush();
    }
}
