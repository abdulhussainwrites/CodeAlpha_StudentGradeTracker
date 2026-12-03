import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Handles saving and loading student data to/from a plain text file.
 *
 * File format (one student per line):
 *   Ali;Maths=85.0;Science=90.0;English=78.5
 */
public class GradeStorage {

    /** Names and subjects must not be empty or contain ';' or '=' (they are used as separators). */
    public static boolean isSafeText(String text) {
        return text != null
                && !text.trim().isEmpty()
                && !text.contains(";")
                && !text.contains("=");
    }

    public static void save(List<Student> students, String filePath) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(filePath), StandardCharsets.UTF_8)) {
            for (Student student : students) {
                StringBuilder line = new StringBuilder(student.getName());
                for (Map.Entry<String, Double> entry : student.getSubjects().entrySet()) {
                    line.append(";").append(entry.getKey()).append("=").append(entry.getValue());
                }
                writer.write(line.toString());
                writer.newLine();
            }
        }
    }

    /** Loads students from the file. If the file does not exist yet, returns an empty list. */
    public static List<Student> load(String filePath) throws IOException {
        List<Student> students = new ArrayList<>();
        Path path = Paths.get(filePath);

        if (!Files.exists(path)) {
            return students;
        }

        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            if (line.trim().isEmpty()) {
                continue;
            }
            String[] parts = line.split(";");
            Student student = new Student(parts[0].trim());

            for (int i = 1; i < parts.length; i++) {
                String[] pair = parts[i].split("=");
                if (pair.length == 2) {
                    try {
                        student.setSubjectMark(pair[0].trim(), Double.parseDouble(pair[1].trim()));
                    } catch (NumberFormatException e) {
                        // skip a damaged entry instead of crashing
                    }
                }
            }
            students.add(student);
        }
        return students;
    }
}