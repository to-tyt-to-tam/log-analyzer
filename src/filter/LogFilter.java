package filter;

import model.LogLevel;

import java.time.LocalDateTime;
import java.util.Set;

public class LogFilter {
    private LocalDateTime from;
    private LocalDateTime to;
    private Set<LogLevel> levels;
    private Order order = Order.ASC;

    public LogFilter() {
    }

    public LocalDateTime getFrom() {
        return from;
    }

    public void setFrom(LocalDateTime from) {
        this.from = from;
    }

    public LocalDateTime getTo() {
        return to;
    }

    public void setTo(LocalDateTime to) {
        this.to = to;
    }

    public Set<LogLevel> getLevels() {
        return levels;
    }

    public void setLevels(Set<LogLevel> levels) {
        this.levels = levels;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public boolean hasDateFilter() {
        return from != null || to != null;
    }

    public boolean hasLevelFilter() {
        return levels != null && !levels.isEmpty();
    }
}
