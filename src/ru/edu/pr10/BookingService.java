package ru.edu.pr10;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

public class BookingService {
    private static final Duration MIN_DURATION = Duration.ofMinutes(15);
    private static final Duration MAX_DURATION = Duration.ofMinutes(528);
    private static final Duration BOOKING_BUFFER = Duration.ZERO;

    private final BookingRepository repo;

    public BookingService(BookingRepository repo) {
        this.repo = Objects.requireNonNull(repo, "Репозиторий обязателен");
    }

    public Booking book(String id, String room, LocalDateTime start, LocalDateTime end,
                        LocalDateTime now) {
        if (id == null || id.isBlank() || now == null) {
            throw new IllegalArgumentException("Укажите id и текущее время");
        }
        validateSlot(room, start, end);
        if (start.isBefore(now)) {
            throw new IllegalArgumentException("Начало бронирования в прошлом");
        }

        synchronized (repo) {
            Optional<Booking> conflict = findConflict(room, start, end);
            if (conflict.isPresent()) {
                throw new IllegalStateException("Конфликт с бронью " + conflict.get().id());
            }
            Booking booking = new Booking(id, room, start, end);
            repo.save(booking);
            return booking;
        }
    }

    public boolean isAvailable(String room, LocalDateTime start, LocalDateTime end) {
        validateSlot(room, start, end);
        return findConflict(room, start, end).isEmpty();
    }

    private Optional<Booking> findConflict(String room, LocalDateTime start, LocalDateTime end) {
        return repo.findByRoom(room).stream()
                .filter(booking -> overlaps(booking, start, end))
                .findFirst();
    }

    boolean overlaps(Booking booking, LocalDateTime start, LocalDateTime end) {
        return Duration.between(booking.end(), start).compareTo(BOOKING_BUFFER) < 0
                && Duration.between(end, booking.start()).compareTo(BOOKING_BUFFER) < 0;
    }

    private void validateSlot(String room, LocalDateTime start, LocalDateTime end) {
        if (room == null || room.isBlank() || start == null || end == null) {
            throw new IllegalArgumentException("Укажите комнату и обе границы интервала");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Окончание должно быть позже начала");
        }
        Duration duration = Duration.between(start, end);
        if (duration.compareTo(MIN_DURATION) < 0 || duration.compareTo(MAX_DURATION) > 0) {
            throw new IllegalArgumentException("Допустимая длительность в минутах: "
                    + MIN_DURATION.toMinutes() + "–" + MAX_DURATION.toMinutes());
        }
    }
}
