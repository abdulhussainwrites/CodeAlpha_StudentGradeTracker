import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.Map;

/**
 * Student Grade Tracker (GUI version) - built with Java Swing.
 * Left side: list of students. Right side: subjects of the selected student.
 * Every change is saved automatically to grades.txt.
 */
public class GradeTrackerGUI extends JFrame {

    private final GradeManager manager;

    // Table models hold the data shown in the tables (cells are read-only)
    private final DefaultTableModel studentModel = new DefaultTableModel(
            new String[]{"Name", "Subjects", "Average", "Grade"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final DefaultTableModel subjectModel = new DefaultTableModel(
            new String[]{"Subject", "Marks"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable studentTable = new JTable(studentModel);
    private final JTable subjectTable = new JTable(subjectModel);
    private final JLabel subjectHeader = new JLabel("Subjects (select a student)");
    private final JLabel statusLabel = new JLabel(" ");

    public GradeTrackerGUI(GradeManager manager) {
        super("Student Grade Tracker - CodeAlpha");
        this.manager = manager;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 520);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Student Grade Tracker", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        add(title, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(1, 2, 10, 0));
        center.add(buildStudentPanel());
        center.add(buildSubjectPanel());
        add(center, BorderLayout.CENTER);

        add(buildBottomPanel(), BorderLayout.SOUTH);

        refreshStudents();
        setStatus("Loaded " + manager.getStudents().size() + " student(s) from " + manager.getFilePath());
    }

    // ---------- Building the screen ----------

    private JPanel buildStudentPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(new JLabel("Students"), BorderLayout.NORTH);

        studentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        studentTable.setRowHeight(24);
        // When a different student is clicked, show their subjects on the right
        studentTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                refreshSubjects();
            }
        });
        panel.add(new JScrollPane(studentTable), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addStudent = new JButton("Add Student");
        JButton removeStudent = new JButton("Remove Student");
        addStudent.addActionListener(e -> onAddStudent());
        removeStudent.addActionListener(e -> onRemoveStudent());
        buttons.add(addStudent);
        buttons.add(removeStudent);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildSubjectPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(subjectHeader, BorderLayout.NORTH);

        subjectTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        subjectTable.setRowHeight(24);
        panel.add(new JScrollPane(subjectTable), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton addSubject = new JButton("Add / Update Subject");
        JButton removeSubject = new JButton("Remove Subject");
        addSubject.addActionListener(e -> onAddSubject());
        removeSubject.addActionListener(e -> onRemoveSubject());
        buttons.add(addSubject);
        buttons.add(removeSubject);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildBottomPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(statusLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton report = new JButton("Summary Report");
        JButton save = new JButton("Save Now");
        report.addActionListener(e -> onShowReport());
        save.addActionListener(e -> autoSave());
        buttons.add(report);
        buttons.add(save);
        panel.add(buttons, BorderLayout.EAST);
        return panel;
    }

    // ---------- Button actions ----------

    private void onAddStudent() {
        String name = JOptionPane.showInputDialog(this, "Student name:", "Add Student", JOptionPane.PLAIN_MESSAGE);
        if (name == null) {
            return; // user pressed Cancel
        }
        if (!GradeStorage.isSafeText(name)) {
            showError("Name cannot be empty or contain ';' or '='.");
            return;
        }
        if (manager.addStudent(name) == null) {
            showError("A student with this name already exists.");
            return;
        }
        autoSave();
        refreshStudents(name.trim());
    }

    private void onRemoveStudent() {
        Student student = getSelectedStudent();
        if (student == null) {
            showError("Please select a student first.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Remove " + student.getName() + " and all their marks?",
                "Confirm", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            manager.removeStudent(student.getName());
            autoSave();
            refreshStudents(null);
        }
    }

    private void onAddSubject() {
        Student student = getSelectedStudent();
        if (student == null) {
            showError("Please select a student first.");
            return;
        }

        JTextField subjectField = new JTextField();
        JTextField markField = new JTextField();
        Object[] form = {"Subject name:", subjectField, "Marks (0-100):", markField};

        int result = JOptionPane.showConfirmDialog(this, form,
                "Add / Update Subject for " + student.getName(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String subject = subjectField.getText().trim();
        if (!GradeStorage.isSafeText(subject)) {
            showError("Subject cannot be empty or contain ';' or '='.");
            return;
        }

        double mark;
        try {
            mark = Double.parseDouble(markField.getText().trim());
        } catch (NumberFormatException ex) {
            showError("Marks must be a number.");
            return;
        }
        if (mark < 0 || mark > 100) {
            showError("Marks must be between 0 and 100.");
            return;
        }

        student.setSubjectMark(subject, mark);
        autoSave();
        refreshStudents(student.getName());
    }

    private void onRemoveSubject() {
        Student student = getSelectedStudent();
        int row = subjectTable.getSelectedRow();
        if (student == null || row < 0) {
            showError("Please select a student and a subject first.");
            return;
        }
        String subject = (String) subjectModel.getValueAt(row, 0);
        student.removeSubject(subject);
        autoSave();
        refreshStudents(student.getName());
    }

    private void onShowReport() {
        JTextArea area = new JTextArea(manager.buildSummaryReport());
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setEditable(false);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(520, 360));
        JOptionPane.showMessageDialog(this, scroll, "Summary Report", JOptionPane.PLAIN_MESSAGE);
    }

    // ---------- Refreshing what is shown ----------

    private void refreshStudents() {
        refreshStudents(getSelectedStudentName());
    }

    /** Reloads the students table and re-selects the given student (if any). */
    private void refreshStudents(String nameToSelect) {
        studentModel.setRowCount(0);
        for (Student s : manager.getStudents()) {
            String avg = s.hasSubjects() ? String.format("%.2f", s.getAverage()) : "-";
            studentModel.addRow(new Object[]{s.getName(), s.getSubjects().size(), avg, s.getLetterGrade()});
        }

        if (nameToSelect != null) {
            for (int i = 0; i < studentModel.getRowCount(); i++) {
                if (studentModel.getValueAt(i, 0).equals(nameToSelect)) {
                    studentTable.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
        refreshSubjects();
    }

    private void refreshSubjects() {
        subjectModel.setRowCount(0);
        Student student = getSelectedStudent();

        if (student == null) {
            subjectHeader.setText("Subjects (select a student)");
            return;
        }

        for (Map.Entry<String, Double> entry : student.getSubjects().entrySet()) {
            subjectModel.addRow(new Object[]{entry.getKey(), String.format("%.2f", entry.getValue())});
        }

        String info = student.hasSubjects()
                ? String.format("Subjects of %s  |  Average: %.2f  |  Grade: %s",
                        student.getName(), student.getAverage(), student.getLetterGrade())
                : "Subjects of " + student.getName() + "  (none added yet)";
        subjectHeader.setText(info);
    }

    // ---------- Small helpers ----------

    private String getSelectedStudentName() {
        int row = studentTable.getSelectedRow();
        return row < 0 ? null : (String) studentModel.getValueAt(row, 0);
    }

    private Student getSelectedStudent() {
        String name = getSelectedStudentName();
        return name == null ? null : manager.findStudent(name);
    }

    private void autoSave() {
        try {
            manager.save();
            setStatus("Saved to " + manager.getFilePath());
        } catch (IOException e) {
            showError("Could not save data: " + e.getMessage());
        }
    }

    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Oops", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // fall back to the default look
        }
        SwingUtilities.invokeLater(() ->
                new GradeTrackerGUI(new GradeManager(GradeManager.DEFAULT_FILE)).setVisible(true));
    }
}