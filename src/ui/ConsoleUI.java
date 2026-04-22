package ui;

import filter.LogFilter;
import filter.Order;
import model.LogEntry;
import model.LogLevel;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ConsoleUI {
    private final List<LogEntry> allLogs;
    private final Scanner scanner;
    private LogFilter currentFilter = new LogFilter();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    public ConsoleUI(List<LogEntry> logs, Scanner scanner) {
        this.allLogs = new ArrayList<>(logs);
        this.scanner = scanner;
    }

    public void start() {
        System.out.println("\n=== Log Analyzer Interactive Mode ===");
        while (true) {
            printMenu();
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    setDateFilter();
                    break;
                case "2":
                    setLevelFilter();
                    break;
                case "3":
                    setSortOrder();
                    break;
                case "4":
                    showFilteredLogs();
                    break;
                case "5":
                    resetFilter();
                    break;
                case "6":
                    System.out.println("Exiting interactive mode.");
                    return;
                default:
                    System.out.println("Invalid choice. Try again.");
            }
        }
    }

    private void printMenu() {
        System.out.println("\nCurrent filter: " + describeFilter());
        System.out.println("1. Filter by date/time range");
        System.out.println("2. Filter by log level(s)");
        System.out.println("3. Set sort order (ASC/DESC)");
        System.out.println("4. Show filtered logs");
        System.out.println("5. Reset all filters");
        System.out.println("6. Exit to main menu");
        System.out.print("Select option: ");
    }

    private String describeFilter() {
        StringBuilder sb = new StringBuilder();
        if (currentFilter.getFrom() != null || currentFilter.getTo() != null) {
            sb.append("Date[");
            sb.append(currentFilter.getFrom() != null ? currentFilter.getFrom().toString() : "beginning");
            sb.append(" - ");
            sb.append(currentFilter.getTo() != null ? currentFilter.getTo().toString() : "end");
            sb.append("] ");
        } else {
            sb.append("Date[all] ");
        }
        if (currentFilter.hasLevelFilter()) {
            sb.append("Levels").append(currentFilter.getLevels()).append(" ");
        } else {
            sb.append("Levels[all] ");
        }
        sb.append("Order[").append(currentFilter.getOrder()).append("]");
        return sb.toString();
    }

    private void setDateFilter() {
        System.out.println("Enter start date (yyyy-MM-dd) or press Enter to skip:");
        String fromStr = scanner.nextLine().trim();
        LocalDateTime from = null;
        if (!fromStr.isEmpty()) {
            try {
                LocalDate date = LocalDate.parse(fromStr, DATE_FORMATTER);
                System.out.println("Enter start time (HH:mm:ss) or press Enter for 00:00:00:");
                String timeStr = scanner.nextLine().trim();
                LocalTime time = timeStr.isEmpty() ? LocalTime.MIN : LocalTime.parse(timeStr, TIME_FORMATTER);
                from = LocalDateTime.of(date, time);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid format. Filter not applied.");
                return;
            }
        }

        System.out.println("Enter end date (yyyy-MM-dd) or press Enter to skip:");
        String toStr = scanner.nextLine().trim();
        LocalDateTime to = null;
        if (!toStr.isEmpty()) {
            try {
                LocalDate date = LocalDate.parse(toStr, DATE_FORMATTER);
                System.out.println("Enter end time (HH:mm:ss) or press Enter for 23:59:59:");
                String timeStr = scanner.nextLine().trim();
                LocalTime time = timeStr.isEmpty() ? LocalTime.MAX : LocalTime.parse(timeStr, TIME_FORMATTER);
                to = LocalDateTime.of(date, time);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid format. Filter not applied.");
                return;
            }
        }

        currentFilter.setFrom(from);
        currentFilter.setTo(to);
        System.out.println("Date filter updated.");
    }

    private void setLevelFilter() {
        System.out.println("Enter log levels separated by commas (INFO,WARN,ERROR,TRACE,DEBUG) or press Enter for all:");
        String levelsStr = scanner.nextLine().trim();
        if (levelsStr.isEmpty()) {
            currentFilter.setLevels(null);
            System.out.println("Level filter cleared.");
            return;
        }
        try {
            Set<LogLevel> levels = Arrays.stream(levelsStr.split(","))
                    .map(String::trim)
                    .map(String::toUpperCase)
                    .map(LogLevel::valueOf)
                    .collect(Collectors.toSet());
            currentFilter.setLevels(levels);
            System.out.println("Level filter updated.");
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid level(s). Filter not applied.");
        }
    }

    private void setSortOrder() {
        System.out.println("Select order: 1 - Ascending, 2 - Descending");
        String choice = scanner.nextLine().trim();
        if ("1".equals(choice)) {
            currentFilter.setOrder(Order.ASC);
            System.out.println("Order set to ascending.");
        } else if ("2".equals(choice)) {
            currentFilter.setOrder(Order.DESC);
            System.out.println("Order set to descending.");
        } else {
            System.out.println("Invalid choice.");
        }
    }

    private void resetFilter() {
        currentFilter = new LogFilter();
        System.out.println("Filters reset.");
    }

    private void showFilteredLogs() {
        Stream<LogEntry> stream = allLogs.stream();

        if (currentFilter.getFrom() != null) {
            stream = stream.filter(log -> !log.getTimestamp().isBefore(currentFilter.getFrom()));
        }
        if (currentFilter.getTo() != null) {
            stream = stream.filter(log -> !log.getTimestamp().isAfter(currentFilter.getTo()));
        }
        if (currentFilter.hasLevelFilter()) {
            stream = stream.filter(log -> currentFilter.getLevels().contains(log.getLevel()));
        }

        Comparator<LogEntry> comparator = Comparator.comparing(LogEntry::getTimestamp);
        if (currentFilter.getOrder() == Order.DESC) {
            comparator = comparator.reversed();
        }
        stream = stream.sorted(comparator);

        List<LogEntry> filtered = stream.toList();

        System.out.println("\n=== Filtered logs (" + filtered.size() + " entries) ===");
        if (filtered.isEmpty()) {
            System.out.println("No logs match the filter.");
        } else {
            filtered.forEach(System.out::println);
        }
        System.out.println("=== End of list ===\n");
    }
}
