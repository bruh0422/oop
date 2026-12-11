package service;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/**
 * Utility class for persisting and restoring {@link CinemaSystem} state via Java serialization.
 */
public final class DataStorage {

    private DataStorage() {
        // Utility class; prevent instantiation.
    }

    public static void save(CinemaSystem system, String filePath) throws IOException {
        if (system == null) {
            throw new IllegalArgumentException("CinemaSystem must not be null.");
        }
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("File path must not be null or blank.");
        }

        ObjectOutputStream oos = null;
        try {
            oos = new ObjectOutputStream(new FileOutputStream(filePath));
            oos.writeObject(system);
            oos.flush();
        } catch (IOException e) {
            throw e;
        } finally {
            if (oos != null) {
                try {
                    oos.close();
                } catch (IOException ignored) {
                    // Best-effort close in finally block.
                }
            }
        }
    }

    public static CinemaSystem load(String filePath) throws IOException, ClassNotFoundException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("File path must not be null or blank.");
        }

        ObjectInputStream ois = null;
        try {
            ois = new ObjectInputStream(new FileInputStream(filePath));
            Object obj = ois.readObject();
            if (!(obj instanceof CinemaSystem)) {
                throw new IOException("Invalid data file format: expected CinemaSystem.");
            }
            return (CinemaSystem) obj;
        } catch (IOException | ClassNotFoundException e) {
            throw e;
        } finally {
            if (ois != null) {
                try {
                    ois.close();
                } catch (IOException ignored) {
                    // Best-effort close in finally block.
                }
            }
        }
    }
}
