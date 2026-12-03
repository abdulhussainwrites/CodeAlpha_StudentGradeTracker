import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents one student and their marks in multiple subjects.
 * Example: Ali -> {Maths=85, Science=90, English=78}
 */
public class Student {

    private final String name;
    // LinkedHashMap keeps subjects in the order they were added
    private final Map<String, Double> subjects = new LinkedHashMap<>();

    public Student(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /** Read-only view of all subjects and marks. */
    public Map<String, Double> getSubjects() {
        return Collections.unmodifiableMap(subjects);
    }

    public boolean hasSubjects() {
        return !subjects.isEmpty();
    }

    /** Adds a subject, or updates its marks if it already exists (ignores upper/lower case). */
    public void setSubjectMark(String subject, double mark) {
        String key = findKey(subject);
        subjects.put(key != null ? key : subject, mark);
    }

    /** Removes a subject. Returns false if the subject was not found. */
    public boolean removeSubject(String subject) {
        String key = findKey(subject);
        if (key == null) {
            return false;
        }
        subjects.remove(key);
        return true;
    }

    /** Returns the marks for a subject, or null if the subject does not exist. */
    public Double getMark(String subject) {
        String key = findKey(subject);
        return key == null ? null : subjects.get(key);
    }

    /** Average of all subject marks (0 if there are no subjects). */
    public double getAverage() {
        if (subjects.isEmpty()) {
            return 0;
        }
        double total = 0;
        for (double mark : subjects.values()) {
            total += mark;
        }
        return total / subjects.size();
    }

    /** Name of the subject with the highest marks (null if no subjects). */
    public String getBestSubject() {
        String best = null;
        for (Map.Entry<String, Double> entry : subjects.entrySet()) {
            if (best == null || entry.getValue() > subjects.get(best)) {
                best = entry.getKey();
            }
        }
        return best;
    }

    /** Name of the subject with the lowest marks (null if no subjects). */
    public String getWeakestSubject() {
        String weakest = null;
        for (Map.Entry<String, Double> entry : subjects.entrySet()) {
            if (weakest == null || entry.getValue() < subjects.get(weakest)) {
                weakest = entry.getKey();
            }
        }
        return weakest;
    }

    /** Letter grade based on the average marks. */
    public String getLetterGrade() {
        if (subjects.isEmpty()) {
            return "N/A";
        }
        double avg = getAverage();
        if (avg >= 90) return "A";
        if (avg >= 80) return "B";
        if (avg >= 70) return "C";
        if (avg >= 60) return "D";
        if (avg >= 40) return "E";
        return "F";
    }

    private String findKey(String subject) {
        for (String key : subjects.keySet()) {
            if (key.equalsIgnoreCase(subject)) {
                return key;
            }
        }
        return null;
    }
}