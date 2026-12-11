package ui;

import service.CinemaHallService;
import service.CinemaSystem;
import service.DataStorage;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.File;
import java.io.IOException;
import java.util.Locale;

/**
 * Top-level Swing JFrame hosting an outer branch-selector tab bar
 * (e.g., Taipei Branch, Kaohsiung Branch, + Add Branch), where each branch
 * holds an independent {@link CinemaBranchPanel} with its own inner tabs and state.
 */
public final class CinemaGUI extends JFrame {
    private static final long serialVersionUID = 1L;

    private final JTabbedPane branchTabbedPane;
    private int lastSelectedBranchIndex = 0;
    private boolean handlingAddBranch = false;

    /**
     * Constructs an empty multi-branch CinemaGUI frame with a "+ Add Branch" tab.
     */
    public CinemaGUI() {
        setTitle("Cinema Ticketing & Hall Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 770);
        setMinimumSize(new Dimension(940, 660));
        setLocationRelativeTo(null);

        branchTabbedPane = new JTabbedPane();
        branchTabbedPane.addTab("+ Add Branch", new JPanel());
        branchTabbedPane.addChangeListener(e -> handleBranchTabChange());

        add(branchTabbedPane, BorderLayout.CENTER);
    }

    /**
     * Convenience constructor for launching with a single branch.
     */
    public CinemaGUI(CinemaHallService service, String dataFilePath) {
        this();
        addBranch("Main Branch", service, dataFilePath);
        selectBranch(0);
    }

    /**
     * Adds a cinema branch tab backed by an independent {@link CinemaHallService} instance.
     */
    public void addBranch(String branchName, CinemaHallService service, String dataFilePath) {
        CinemaBranchPanel branchPanel = new CinemaBranchPanel(branchName, service, dataFilePath);
        int insertIdx = Math.max(0, branchTabbedPane.getTabCount() - 1);
        handlingAddBranch = true;
        try {
            branchTabbedPane.insertTab(branchPanel.getBranchName(), null, branchPanel,
                    "Data file: " + branchPanel.getDataFilePath(), insertIdx);
            branchTabbedPane.setSelectedIndex(insertIdx);
            lastSelectedBranchIndex = insertIdx;
        } finally {
            handlingAddBranch = false;
        }
    }

    /**
     * Selects the branch tab at the given index (ignoring the trailing "+ Add Branch" tab).
     */
    public void selectBranch(int index) {
        int branchCount = branchTabbedPane.getTabCount() - 1;
        if (index >= 0 && index < branchCount) {
            handlingAddBranch = true;
            try {
                branchTabbedPane.setSelectedIndex(index);
                lastSelectedBranchIndex = index;
            } finally {
                handlingAddBranch = false;
            }
        }
    }

    private void handleBranchTabChange() {
        if (handlingAddBranch) {
            return;
        }
        int selected = branchTabbedPane.getSelectedIndex();
        int addTabIndex = branchTabbedPane.getTabCount() - 1;
        if (selected != addTabIndex) {
            if (selected >= 0) {
                lastSelectedBranchIndex = selected;
            }
            return;
        }

        handlingAddBranch = true;
        try {
            String rawName = JOptionPane.showInputDialog(
                    this,
                    "Enter new cinema branch name (e.g., Taichung Branch):",
                    "Add New Branch",
                    JOptionPane.PLAIN_MESSAGE
            );
            if (rawName == null || rawName.isBlank()) {
                restorePreviousBranchSelection();
                return;
            }
            String branchName = rawName.trim();
            String slug = branchName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_")
                    .replaceAll("^_+|_+$", "");
            if (slug.isEmpty()) {
                slug = "branch_" + addTabIndex;
            }
            String filePath = "cinema_" + slug + ".ser";
            CinemaSystem newBranchSystem = loadOrSeedBranch(filePath);
            int insertIdx = branchTabbedPane.getTabCount() - 1;
            CinemaBranchPanel panel = new CinemaBranchPanel(branchName, newBranchSystem, filePath);
            branchTabbedPane.insertTab(branchName, null, panel, "Data file: " + filePath, insertIdx);
            branchTabbedPane.setSelectedIndex(insertIdx);
            lastSelectedBranchIndex = insertIdx;
        } finally {
            handlingAddBranch = false;
        }
    }

    private void restorePreviousBranchSelection() {
        int branchCount = branchTabbedPane.getTabCount() - 1;
        if (branchCount > 0) {
            int safeIndex = Math.min(Math.max(0, lastSelectedBranchIndex), branchCount - 1);
            branchTabbedPane.setSelectedIndex(safeIndex);
        }
    }

    private CinemaSystem loadOrSeedBranch(String filePath) {
        File file = new File(filePath);
        if (file.exists()) {
            try {
                return DataStorage.load(filePath);
            } catch (IOException | ClassNotFoundException ignored) {
                // Fall back to fresh seeded branch if unreadable
            }
        }
        CinemaSystem system = new CinemaSystem();
        system.seedSampleData();
        return system;
    }
}
