package analyzer;

import model.LogEntry;
import model.LogLevel;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class LogAnalyzer {
    private final List<LogEntry> logs;

    public LogAnalyzer(List<LogEntry> logs) {
        this.logs = List.copyOf(logs); // неизменяемая копия
    }

    /**
     * Генерирует отчёт по логам и записывает его в файл.
     *
     * @param outputPath путь к выходному файлу (например, report.txt)
     * @throws IOException если произошла ошибка ввода-вывода при записи файла
     */
    public void generateReport(Path outputPath) throws IOException {
        // try-with-resources автоматически закроет BufferedWriter
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath)) {
            writer.write("=== LOG ANALYSIS REPORT ===\n\n");

            // 4.1 Общее количество
            writer.write("Total logs: " + logs.size() + "\n\n");

            // 4.2 Количество по уровням
            Map<LogLevel, Long> levelCounts = logs.stream()
                    .collect(Collectors.groupingBy(LogEntry::getLevel, Collectors.counting()));
            writer.write("Counts by level:\n");
            for (LogLevel level : LogLevel.values()) {
                writer.write(String.format("  %s: %d%n", level, levelCounts.getOrDefault(level, 0L)));
            }
            writer.write("\n");

            // 4.3 Промежуток времени (минимальный и максимальный timestamp)
            Optional<LocalDateTime> min = logs.stream()
                    .map(LogEntry::getTimestamp)
                    .min(Comparator.naturalOrder());
            Optional<LocalDateTime> max = logs.stream()
                    .map(LogEntry::getTimestamp)
                    .max(Comparator.naturalOrder());
            writer.write("Time range:\n");
            writer.write("  Start: " + min.map(LocalDateTime::toString).orElse("N/A") + "\n");
            writer.write("  End:   " + max.map(LocalDateTime::toString).orElse("N/A") + "\n\n");

            // 4.4 Группировка по дням
            Map<LocalDate, Long> logsByDay = logs.stream()
                    .collect(Collectors.groupingBy(
                            e -> e.getTimestamp().toLocalDate(),
                            Collectors.counting()
                    ));
            writer.write("Logs per day:\n");
            logsByDay.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(e -> {
                        try {
                            writer.write(String.format("  %s: %d%n", e.getKey(), e.getValue()));
                        } catch (IOException ex) {
                            throw new RuntimeException(ex); // не должно случиться, но оборачиваем
                        }
                    });
            writer.write("\n");

            // 4.5 Самый «ошибочный» день (максимальное количество ERROR)
            Map<LocalDate, Long> errorsByDay = logs.stream()
                    .filter(e -> e.getLevel() == LogLevel.ERROR)
                    .collect(Collectors.groupingBy(
                            e -> e.getTimestamp().toLocalDate(),
                            Collectors.counting()
                    ));
            Optional<Map.Entry<LocalDate, Long>> mostErrorDay = errorsByDay.entrySet().stream()
                    .max(Map.Entry.comparingByValue());
            writer.write("Day with most errors:\n");
            if (mostErrorDay.isPresent()) {
                writer.write(String.format("  %s (%d errors)%n",
                        mostErrorDay.get().getKey(), mostErrorDay.get().getValue()));
            } else {
                writer.write("  No errors found.\n");
            }
            writer.write("\n");

            // 4.6 Топ сообщений (сортировка по убыванию частоты)
            Map<String, Long> messageCounts = logs.stream()
                    .collect(Collectors.groupingBy(LogEntry::getMessage, Collectors.counting()));
            writer.write("Top messages:\n");
            messageCounts.entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(10)
                    .forEach(e -> {
                        try {
                            writer.write(String.format("  %s — %d%n", e.getKey(), e.getValue()));
                        } catch (IOException ex) {
                            throw new RuntimeException(ex);
                        }
                    });

            writer.write("\n=== END OF REPORT ===\n");
        }
    }

    public List<LogEntry> getLogs() {
        return logs;
    }
}
