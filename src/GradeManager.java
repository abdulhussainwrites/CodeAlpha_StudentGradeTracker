import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The "brain" of the app. Both the console version and the GUI version use this class,
 * so the rules (add, remove, report, save) are written only once.
 */
public class GradeManager {

    public static final String DEFAULT_FILE = "grades.txt";
    public static final double PASS_MARK = 40;

    private final List<Student> students = new ArrayList<>();
    private final String filePath;

    public GradeManager(String filePath) {
        this.filePath = filePath;
        try {
            students.addAll(GradeStorage.load(filePath));
        } catch (IOException e) {
            System.err.println("Could not load saved data: " + e.getMessage());
        }
    }

    public String getFilePath() {
        return filePath;
    }

    public List<Student> getStudents() {
        return students;
    }

    /** Finds a student by name (ignores upper/lower case). Returns null if not found. */
    public Student findStudent(String name) {
        for (Student s : students) {
            if (s.getName().equalsIgnoreCase(name.trim())) {
                return s;
            }
        }
        return null;
    }

    /** Adds a new student. Returns null if a student with this name already exists. */
    public Student addStudent(String name) {
        if (findStudent(name) != null) {
            return null;
        }
        Student student = new Student(name.trim());
        students.add(student);
        return student;
    }

    public boolean removeStudent(String name) {
        Student s = findStudent(name);
        return s != null && students.remove(s);
    }

    public void save() throws IOException {
        GradeStorage.save(students, filePath);
    }

    /** Builds the full text summary report (average, highest, lowest, subject-wise, pass/fail). */
    public String buildSummaryReport() {
        if (students.isEmpty()) {
            return "No students available for a report.";
        }

        double sumOfMarks = 0;
        int countOfMarks = 0;
        int gradedStudents = 0;
        int passed = 0;

        Student topStudent = null;
        Student bottomStudent = null;

        double highestMark = -1;
        String highestStudent = "", highestSubject = "";
        double lowestMark = 101;
        String lowestStudent = "", lowestSubject = "";

        Map<String, SubjectStat> subjectStats = new LinkedHashMap<>();

        for (Student s : students) {
            if (!s.hasSubjects()) {
                continue;
            }
            gradedStudents++;
            if (s.getAverage() >= PASS_MARK) {
                passed++;
            }
            if (topStudent == null || s.getAverage() > topStudent.getAverage()) {
                topStudent = s;
            }
            if (bottomStudent == null || s.getAverage() < bottomStudent.getAverage()) {
                bottomStudent = s;
            }

            for (Map.Entry<String, Double> entry : s.getSubjects().entrySet()) {
                double mark = entry.getValue();
                sumOfMarks += mark;
                countOfMarks++;

                if (mark > highestMark) {
                    highestMark = mark;
                    highestStudent = s.getName();
                    highestSubject = entry.getKey();
                }
                if (mark < lowestMark) {
                    lowestMark = mark;
                    lowestStudent = s.getName();
                    lowestSubject = entry.getKey();
                }

                String key = entry.getKey().toLowerCase();
                SubjectStat stat = subjectStats.get(key);
                if (stat == null) {
                    stat = new SubjectStat(entry.getKey());
                    subjectStats.put(key, stat);
                }
                stat.add(mark);
            }
        }

        if (gradedStudents == 0) {
            return "Students exist, but no marks have been entered yet.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("========== SUMMARY REPORT ==========\n");
        sb.append("Total students        : ").append(students.size()).append("\n");
        sb.append("Students with marks   : ").append(gradedStudents).append("\n");
        sb.append(String.format("Overall average       : %.2f%n", sumOfMarks / countOfMarks));
        sb.append(String.format("Highest single score  : %.2f (%s - %s)%n", highestMark, highestStudent, highestSubject));
        sb.append(String.format("Lowest single score   : %.2f (%s - %s)%n", lowestMark, lowestStudent, lowestSubject));
        sb.append(String.format("Top student           : %s (avg %.2f)%n", topStudent.getName(), topStudent.getAverage()));
        sb.append(String.format("Needs most support    : %s (avg %.2f)%n", bottomStudent.getName(), bottomStudent.getAverage()));
        sb.append("Passed (avg >= 40)    : ").append(passed).append("\n");
        sb.append("Failed (avg < 40)     : ").append(gradedStudents - passed).append("\n");

        sb.append("\n--- Subject-wise average ---\n");
        for (SubjectStat stat : subjectStats.values()) {
            sb.append(String.format("%-15s : %.2f  (%d student(s))%n", stat.name, stat.sum / stat.count, stat.count));
        }
        sb.append("====================================\n");
        return sb.toString();
    }

    /** Small helper to collect totals for one subject. */
    private static class SubjectStat {
        final String name;
        double sum = 0;
        int count = 0;

        SubjectStat(String name) {
            this.name = name;
        }

        void add(double mark) {
            sum += mark;
            count++;
        }
    }
}