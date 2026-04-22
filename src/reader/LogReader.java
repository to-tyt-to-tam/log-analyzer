package reader;

import model.LogEntry;
import parser.LogParser;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class LogReader {

    public static List<LogEntry> read(Path path, Scanner scanner) throws IOException {
        String fileName = path.getFileName().toString().toLowerCase();
        if (fileName.endsWith(".log")) {
            return readFromLogFile(path);
        } else if (fileName.endsWith(".zip")) {
            return readFromZip(path, scanner != null ? scanner : new Scanner(System.in));
        } else {
            throw new IllegalArgumentException("Unsupported file type: " + fileName);
        }
    }

    public static List<LogEntry> read(Path path) throws IOException {
        return read(path, null);
    }

    // чтение файла с логами
    private static List<LogEntry> readFromLogFile(Path path) throws IOException {
        List<LogEntry> entries = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    entries.add(LogParser.parse(line));
                } catch (Exception e) {
                    System.err.println("Warning: skipping invalid log line #" + lineNumber + " in " + path.getFileName());
                    System.err.println("  Line: " + line);
                    System.err.println("  Reason: " + e.getMessage());
                }
            }
        }
        return entries;
    }

    // чтение архива с логами
    private static List<LogEntry> readFromZip(Path path, Scanner scanner) throws IOException {
        // Первый проход: собираем имена всех .log файлов в архиве
        List<String> logFileNames = new ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (!entry.isDirectory() && entry.getName().toLowerCase().endsWith(".log")) {
                    logFileNames.add(entry.getName());
                }
                zis.closeEntry();
            }
        }

        if (logFileNames.isEmpty()) {
            throw new IOException("No .log files found in the archive: " + path);
        }

        String chosenFile;
        if (logFileNames.size() == 1) {
            chosenFile = logFileNames.getFirst();
            System.out.println("Found single log file in archive: " + chosenFile);
        } else {
            System.out.println("Available .log files in archive:");
            for (int i = 0; i < logFileNames.size(); i++) {
                System.out.printf("  %d. %s%n", i + 1, logFileNames.get(i));
            }
            int choice = -1;
            while (choice < 1 || choice > logFileNames.size()) {
                System.out.print("Select file number (1-" + logFileNames.size() + "): ");
                if (scanner.hasNextInt()) {
                    choice = scanner.nextInt();
                    scanner.nextLine(); // очистка буфера
                } else {
                    scanner.nextLine(); // пропустить некорректный ввод
                }
            }
            chosenFile = logFileNames.get(choice - 1);
        }

        // Второй проход: читаем содержимое выбранного файла
        List<LogEntry> entries = new ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.getName().equals(chosenFile)) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(zis, StandardCharsets.UTF_8));
                    String line;
                    int lineNumber = 0;
                    while ((line = reader.readLine()) != null) {
                        lineNumber++;
                        if (line.trim().isEmpty()) {
                            continue;
                        }
                        try {
                            entries.add(LogParser.parse(line));
                        } catch (Exception e) {
                            System.err.println("Warning: skipping invalid log line #" + lineNumber + " in archive file " + chosenFile);
                            System.err.println("  Line: " + line);
                            System.err.println("  Reason: " + e.getMessage());
                        }
                    }
                    break;
                }
                zis.closeEntry();
            }
        }

        System.out.println("Loaded " + entries.size() + " valid entries from " + chosenFile);
        return entries;
    }
}
