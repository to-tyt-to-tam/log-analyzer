import analyzer.LogAnalyzer;
import model.LogEntry;
import reader.LogReader;
import ui.ConsoleUI;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Stream;

public class Main {
    public static void main(String[] args) {
        /*
         * Запуск из командной строки:
         *   java Main <путь_к_файлу>   – указать файл .log или .zip
         *   java Main                  – без аргументов, интерактивный выбор файла из папки src/.
         */
        Scanner scanner = new Scanner(System.in);
        Path inputPath = null;

        if (args.length >= 1) {
            // Запуск с аргументом командной строки
            inputPath = Paths.get(args[0]);
        } else {
            // Запуск из IDE без аргументов – ищем файлы в src/ или текущей папке
            inputPath = selectFileInteractively(scanner);
        }

        if (inputPath == null) {
            System.err.println("No log file selected. Exiting.");
            scanner.close();
            System.exit(1);
        }

        List<LogEntry> logs;
        try {
            logs = LogReader.read(inputPath, scanner);
            System.out.println("Total loaded: " + logs.size() + " log entries.");
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            scanner.close();
            return;
        }

        // Генерация отчёта
        LogAnalyzer analyzer = new LogAnalyzer(logs);
        Path reportPath = Paths.get("report.txt");
        try {
            analyzer.generateReport(reportPath);
            System.out.println("Report generated: " + reportPath.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("Error writing report: " + e.getMessage());
        }

        // Запуск интерактивного режима
        ConsoleUI ui = new ConsoleUI(logs, scanner);
        ui.start();

        scanner.close();
        System.out.println("Program finished.");
    }

    /**
     * Интерактивный выбор файла из папки src (или текущей директории).
     * Ищет файлы с расширениями .log и .zip.
     *
     * @param scanner Scanner для ввода
     * @return выбранный путь или null, если файлов нет или пользователь отказался
     */
    private static Path selectFileInteractively(Scanner scanner) {
        // Сначала проверяем папку src, если она существует, иначе текущую директорию
        Path searchDir = Paths.get("src");
        if (!Files.isDirectory(searchDir)) {
            searchDir = Paths.get("."); // текущая рабочая директория
        }

        System.out.println("Searching for .log and .zip files in: " + searchDir.toAbsolutePath());

        List<Path> foundFiles = new ArrayList<>();
        try (Stream<Path> stream = Files.list(searchDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        return name.endsWith(".log") || name.endsWith(".zip");
                    })
                    .forEach(foundFiles::add);
        } catch (IOException e) {
            System.err.println("Error scanning directory: " + e.getMessage());
            return null;
        }

        if (foundFiles.isEmpty()) {
            System.err.println("No .log or .zip files found in " + searchDir);
            return null;
        }

        // Если один файл – выбираем автоматически
        if (foundFiles.size() == 1) {
            Path single = foundFiles.getFirst();
            System.out.println("Found single file: " + single.getFileName());
            return single;
        }

        // Иначе предлагаем выбор
        System.out.println("Found the following files:");
        for (int i = 0; i < foundFiles.size(); i++) {
            System.out.printf("  %d. %s%n", i + 1, foundFiles.get(i).getFileName());
        }
        System.out.print("Select file number (1-" + foundFiles.size() + "): ");

        int choice = -1;
        while (choice < 1 || choice > foundFiles.size()) {
            if (scanner.hasNextInt()) {
                choice = scanner.nextInt();
                scanner.nextLine(); // очистка буфера
            } else {
                scanner.nextLine(); // пропускаем некорректный ввод
                System.out.print("Please enter a number between 1 and " + foundFiles.size() + ": ");
            }
        }

        return foundFiles.get(choice - 1);
    }
}
