package parser;

import model.LogEntry;
import model.LogLevel;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LogParser {
    // Паттерн для поиска уровня логирования
    private static final Pattern LEVEL_PATTERN =
            Pattern.compile("\\s+(INFO|WARN|ERROR|TRACE|DEBUG)\\s+");

    // Список всех поддерживаемых форматов временных меток
    private static final List<DateTimeFormatter> TIMESTAMP_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSS"), // ISO с точкой
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS"),   // пробел + точка + микросекунды
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"),      // пробел + точка + миллисекунды
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss,SSSSSS"),   // пробел + запятая + микросекунды
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss,SSS"),      // пробел + запятая + миллисекунды
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")           // без дробной части
    );

    public static LogEntry parse(String line) {
        Matcher matcher = LEVEL_PATTERN.matcher(line);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Invalid log line (no level found): " + line);
        }

        int levelStart = matcher.start() + 1; // пропускаем ведущий пробел
        int levelEnd = matcher.end() - 1;     // до trailing пробела

        String timestampStr = line.substring(0, levelStart).trim();
        String levelStr = line.substring(levelStart, levelEnd).trim();
        String message = line.substring(levelEnd).trim();

        LogLevel level = LogLevel.valueOf(levelStr.toUpperCase());
        LocalDateTime timestamp = parseTimestamp(timestampStr);

        return new LogEntry(timestamp, level, message);
    }

    private static LocalDateTime parseTimestamp(String timestampStr) {
        DateTimeParseException lastException = null;
        for (DateTimeFormatter formatter : TIMESTAMP_FORMATTERS) {
            try {
                return LocalDateTime.parse(timestampStr, formatter);
            } catch (DateTimeParseException e) {
                lastException = e;
            }
        }
        throw new DateTimeParseException(
                "Could not parse timestamp: '" + timestampStr + "'",
                timestampStr, 0, lastException);
    }
}
