import exception.BookingException;
import model.CinemaHall;
import model.Movie;
import service.CinemaSystem;
import service.DataStorage;
import ui.CinemaGUI;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;

/**
 * Application entry point for the multi-branch Cinema Ticketing and Hall Management System.
 */
public class Main {

    private static final String TAIPEI_DATA_FILE = "cinema_taipei.ser";
    private static final String KAOHSIUNG_DATA_FILE = "cinema_kaohsiung.ser";

    public static void main(String[] args) {
        CinemaSystem taipei = loadOrSeedTaipei();
        CinemaSystem kaohsiung = loadOrSeedKaohsiung();

        SwingUtilities.invokeLater(() -> {
            CinemaGUI gui = new CinemaGUI();
            gui.addBranch("Taipei Branch", taipei, TAIPEI_DATA_FILE);
            gui.addBranch("Kaohsiung Branch", kaohsiung, KAOHSIUNG_DATA_FILE);
            gui.selectBranch(0);
            gui.setVisible(true);
        });
    }

    private static CinemaSystem loadOrSeedTaipei() {
        CinemaSystem loaded = tryLoad(TAIPEI_DATA_FILE);
        if (loaded != null) {
            return loaded;
        }
        CinemaSystem system = new CinemaSystem();
        system.seedSampleData();
        return system;
    }

    private static CinemaSystem loadOrSeedKaohsiung() {
        CinemaSystem loaded = tryLoad(KAOHSIUNG_DATA_FILE);
        if (loaded != null) {
            return loaded;
        }
        CinemaSystem system = new CinemaSystem();
        try {
            Movie m1 = system.addMovie("Dune: Part Two", "Sci-Fi", 166, 16.00);
            Movie m2 = system.addMovie("Your Name", "Animation", 106, 13.00);
            Movie m3 = system.addMovie("The Dark Knight", "Action", 152, 14.50);

            CinemaHall h1 = system.addHall("Kaohsiung Hall A (Dolby)", 4, 6);
            CinemaHall h2 = system.addHall("Kaohsiung Hall B (Standard)", 3, 5);

            system.addShow(m1.getMovieId(), h1.getHallId(), "2026-12-10 18:00");
            system.addShow(m2.getMovieId(), h2.getHallId(), "2026-12-10 19:30");
            system.addShow(m3.getMovieId(), h1.getHallId(), "2026-12-10 21:45");
        } catch (BookingException e) {
            system.seedSampleData();
        }
        return system;
    }

    private static CinemaSystem tryLoad(String filePath) {
        File dataFile = new File(filePath);
        if (!dataFile.exists()) {
            return null;
        }
        try {
            return DataStorage.load(filePath);
        } catch (IOException | ClassNotFoundException ex) {
            JOptionPane.showMessageDialog(
                    null,
                    "Failed to load saved data from " + filePath + " (" + ex.getMessage()
                            + ").\nStarting with sample data instead.",
                    "Data Load Warning",
                    JOptionPane.WARNING_MESSAGE
            );
            return null;
        }
    }
}
