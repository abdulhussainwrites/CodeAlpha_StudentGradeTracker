import java.io.IOException;
import java.util.Map;
import java.util.Scanner;

/**
 * Student Grade Tracker (Console version) - CodeAlpha Java Internship, Task 1
 * Features: multiple subjects per student, file saving, summary report.
 * Run the GUI version with: java GradeTrackerGUI
 */
public class StudentGradeTracker {

    private static final GradeManager manager = new GradeManager(GradeManager.DEFAULT_FILE);
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("=====================================");
        System.out.println("   STUDENT GRADE TRACKER (CodeAlpha) ");
        System.out.println("=====================================");
        System.out.println("Loaded " + manager.getStudents().size() + " student(s) from " + manager.getFilePath());

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1:
                    addStudent();
                    break;
                case 2:
                    setSubjectMark();
                    break;
                case 3:
                    removeSubject();
                    break;
                case 4:
                    viewAllStudents();
                    break;
                case 5:
                    viewStudentDetails();
                    break;
                case 6:
                    removeStudent();
                    break;
                case 7:
                    System.out.println("\n" + manager.buildSummaryReport());
                    break;
                case 8:
                    autoSave();
                    running = false;
                    System.out.println("Data saved. Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice. Please pick 1-8.");
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n----------- MENU -----------");
        System.out.println("1. Add a student");
        System.out.println("2. Add / update a subject mark");
        System.out.println("3. Remove a subject from a student");
        System.out.println("4. View all students");
        System.out.println("5. View one student's details");
        System.out.println("6. Remove a student");
        System.out.println("7. Summary report");
        System.out.println("8. Save & Exit");
        System.out.println("----------------------------");
    }

    // ---------- Features ----------

    private static void addStudent() {
        String name = readSafeText("Enter student name: ");
        Student student = manager.addStudent(name);

        if (student == null) {
            System.out.println("A student with this name already exists.");
            return;
        }
        System.out.println("Student added!");

        while (readYesNo("Add a subject mark for " + student.getName() + "? (y/n): ")) {
            String subject = readSafeText("  Subject name: ");
            double mark = readMark("  Marks (0-100): ");
            student.setSubjectMark(subject, mark);
        }
        autoSave();
    }

    private static void setSubjectMark() {
        Student student = askForStudent();
        if (student == null) return;

        String subject = readSafeText("Subject name: ");
        double mark = readMark("Marks (0-100): ");
        student.setSubjectMark(subject, mark);
        System.out.println("Saved " + subject + " = " + mark + " for " + student.getName());
        autoSave();
    }

    private static void removeSubject() {
        Student student = askForStudent();
        if (student == null) return;

        String subject = readSafeText("Subject to remove: ");
        if (student.removeSubject(subject)) {
            System.out.println("Subject removed.");
            autoSave();
        } else {
            System.out.println("Subject not found for this student.");
        }
    }

    private static void viewAllStudents() {
        if (manager.getStudents().isEmpty()) {
            System.out.println("No students yet. Add some first.");
            return;
        }

        System.out.println(String.format("\n%-4s %-20s %-9s %-9s %-6s", "No.", "Name", "Subjects", "Average", "Grade"));
        System.out.println("-----------------------------------------------------");
        int i = 1;
        for (Student s : manager.getStudents()) {
            String avg = s.hasSubjects() ? String.format("%.2f", s.getAverage()) : "-";
            System.out.println(String.format("%-4d %-20s %-9d %-9s %-6s",
                    i++, s.getName(), s.getSubjects().size(), avg, s.getLetterGrade()));
        }
    }

    private static void viewStudentDetails() {
        Student student = askForStudent();
        if (student == null) return;

        System.out.println("\nStudent: " + student.getName());
        if (!student.hasSubjects()) {
            System.out.println("No subjects added yet.");
            return;
        }

        System.out.println(String.format("%-20s %s", "Subject", "Marks"));
        System.out.println("-----------------------------");
        for (Map.Entry<String, Double> entry : student.getSubjects().entrySet()) {
            System.out.println(String.format("%-20s %.2f", entry.getKey(), entry.getValue()));
        }
        System.out.println("-----------------------------");
        System.out.println(String.format("Average       : %.2f (Grade %s)", student.getAverage(), student.getLetterGrade()));
        System.out.println(String.format("Best subject  : %s (%.2f)", student.getBestSubject(), student.getMark(student.getBestSubject())));
        System.out.println(String.format("Weakest       : %s (%.2f)", student.getWeakestSubject(), student.getMark(student.getWeakestSubject())));
    }

    private static void removeStudent() {
        if (manager.getStudents().isEmpty()) {
            System.out.println("No students to remove.");
            return;
        }
        String name = readSafeText("Enter the name of the student to remove: ");
        if (manager.removeStudent(name)) {
            System.out.println("Student removed.");
            autoSave();
        } else {
            System.out.println("Student not found.");
        }
    }

    // ---------- Helper methods ----------

    private static Student askForStudent() {
        if (manager.getStudents().isEmpty()) {
            System.out.println("No students yet. Add one first.");
            return null;
        }
        String name = readSafeText("Enter student name: ");
        Student student = manager.findStudent(name);
        if (student == null) {
            System.out.println("Student not found.");
        }
        return student;
    }

    private static void autoSave() {
        try {
            manager.save();
        } catch (IOException e) {
            System.out.println("Warning: could not save data - " + e.getMessage());
        }
    }

    private static String readSafeText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (GradeStorage.isSafeText(input)) {
                return input;
            }
            System.out.println("Input cannot be empty or contain ';' or '='. Try again.");
        }
    }

    private static boolean readYesNo(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim().toLowerCase();
            if (input.equals("y") || input.equals("yes")) return true;
            if (input.equals("n") || input.equals("no")) return false;
            System.out.println("Please type y or n.");
        }
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private static double readMark(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                double mark = Double.parseDouble(scanner.nextLine().trim());
                if (mark >= 0 && mark <= 100) {
                    return mark;
                }
                System.out.println("Marks must be between 0 and 100.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
}