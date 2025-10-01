// Save as ToDoApp.java
import javax.swing.*;
import javax.swing.event.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.ArrayList;

public class ToDoApp {
    private static final String SAVE_FILENAME = System.getProperty("user.home") + File.separator + "tasks.dat";

    static class Task implements Serializable {
        private static final long serialVersionUID = 1L;
        String text;
        boolean done;

        Task(String text) {
            this.text = text;
            this.done = false;
        }

        @Override
        public String toString() {
            return text;
        }
    }

    private final DefaultListModel<Task> listModel = new DefaultListModel<>();
    private final JList<Task> taskList = new JList<>(listModel);
    private final JTextField inputField = new JTextField();

    public ToDoApp() {
        loadTasks(); // load existing tasks on startup
        createAndShowGUI();
    }

    private void createAndShowGUI() {
        JFrame frame = new JFrame("To-Do App (Java Swing)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(500, 600);
        frame.setLocationRelativeTo(null);

        // Top panel: input + add button
        JPanel topPanel = new JPanel(new BorderLayout(6, 6));
        inputField.setToolTipText("Enter a task and press Enter or click Add");
        topPanel.add(inputField, BorderLayout.CENTER);
        JButton addButton = new JButton("Add");
        topPanel.add(addButton, BorderLayout.EAST);

        // Buttons panel: Edit, Toggle Complete, Delete
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        JButton editButton = new JButton("Edit");
        JButton toggleButton = new JButton("Toggle Complete");
        JButton deleteButton = new JButton("Delete");
        buttonsPanel.add(editButton);
        buttonsPanel.add(toggleButton);
        buttonsPanel.add(deleteButton);

        // List setup
        taskList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        taskList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Task) {
                    Task t = (Task) value;
                    // use basic HTML to display strike-through for completed tasks
                    if (t.done) {
                        label.setText("<html><strike>" + escapeHtml(t.text) + "</strike></html>");
                    } else {
                        label.setText(escapeHtml(t.text));
                    }
                }
                return label;
            }

            private String escapeHtml(String s) {
                return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            }
        });

        JScrollPane scrollPane = new JScrollPane(taskList);

        // Menu bar with Save / Load / Exit
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("File");
        JMenuItem saveItem = new JMenuItem("Save");
        JMenuItem loadItem = new JMenuItem("Load");
        JMenuItem exitItem = new JMenuItem("Exit");
        fileMenu.add(saveItem);
        fileMenu.add(loadItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);
        menuBar.add(fileMenu);
        frame.setJMenuBar(menuBar);

        // Layout
        Container cp = frame.getContentPane();
        cp.setLayout(new BorderLayout(8, 8));
        cp.add(topPanel, BorderLayout.NORTH);
        cp.add(scrollPane, BorderLayout.CENTER);
        cp.add(buttonsPanel, BorderLayout.SOUTH);

        // Actions
        addButton.addActionListener(e -> addTaskFromInput());
        inputField.addActionListener(e -> addTaskFromInput()); // Enter key

        deleteButton.addActionListener(e -> deleteSelectedTask());
        toggleButton.addActionListener(e -> toggleSelectedTaskDone());
        editButton.addActionListener(e -> editSelectedTask());

        saveItem.addActionListener(e -> saveTasks());
        loadItem.addActionListener(e -> { loadTasks(); refreshList(); });
        exitItem.addActionListener(e -> {
            saveTasks();
            System.exit(0);
        });

        // Double-click to toggle done
        taskList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int idx = taskList.locationToIndex(e.getPoint());
                    if (idx >= 0) {
                        listModel.get(idx).done = !listModel.get(idx).done;
                        taskList.repaint();
                    }
                }
            }
        });

        // Keep buttons state in sync with selection
        ListSelectionListener selectionListener = e -> {
            boolean has = taskList.getSelectedIndex() != -1;
            editButton.setEnabled(has);
            deleteButton.setEnabled(has);
            toggleButton.setEnabled(has);
        };
        taskList.addListSelectionListener(selectionListener);
        // initialize buttons state
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
        toggleButton.setEnabled(false);

        frame.setVisible(true);
    }

    private void addTaskFromInput() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) {
            JOptionPane.showMessageDialog(null, "Please enter a task.", "Empty task", JOptionPane.WARNING_MESSAGE);
            return;
        }
        listModel.addElement(new Task(text));
        inputField.setText("");
    }

    private void deleteSelectedTask() {
        int idx = taskList.getSelectedIndex();
        if (idx >= 0) {
            int confirm = JOptionPane.showConfirmDialog(null, "Delete selected task?", "Confirm delete", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                listModel.remove(idx);
            }
        }
    }

    private void toggleSelectedTaskDone() {
        int idx = taskList.getSelectedIndex();
        if (idx >= 0) {
            Task t = listModel.get(idx);
            t.done = !t.done;
            taskList.repaint();
        }
    }

    private void editSelectedTask() {
        int idx = taskList.getSelectedIndex();
        if (idx >= 0) {
            Task t = listModel.get(idx);
            String newText = JOptionPane.showInputDialog(null, "Edit task:", t.text);
            if (newText != null) {
                newText = newText.trim();
                if (!newText.isEmpty()) {
                    t.text = newText;
                    taskList.repaint();
                } else {
                    JOptionPane.showMessageDialog(null, "Task cannot be empty.", "Invalid", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    // Persistence: save/load the ArrayList<Task> using serialization
    private void saveTasks() {
        ArrayList<Task> tasks = new ArrayList<>();
        for (int i = 0; i < listModel.size(); i++) {
            tasks.add(listModel.get(i));
        }
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(SAVE_FILENAME))) {
            oos.writeObject(tasks);
            JOptionPane.showMessageDialog(null, "Saved " + tasks.size() + " tasks to:\n" + SAVE_FILENAME, "Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Failed to save tasks:\n" + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    private void loadTasks() {
        File f = new File(SAVE_FILENAME);
        if (!f.exists()) return;
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(f))) {
            Object obj = ois.readObject();
            if (obj instanceof ArrayList) {
                ArrayList<Task> tasks = (ArrayList<Task>) obj;
                listModel.clear();
                for (Task t : tasks) listModel.addElement(t);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Failed to load tasks (file might be corrupt):\n" + e.getMessage(),
                    "Load error", JOptionPane.WARNING_MESSAGE);
            e.printStackTrace();
        }
    }

    private void refreshList() {
        taskList.repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ToDoApp::new);
    }
}
