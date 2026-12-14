package ru.edu.pr10;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

public class SelfCheck {
    private static final LocalDateTime START = LocalDateTime.of(2026, 10, 1, 10, 0);
    private static final LocalDateTime END = START.plusHours(1);

    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        checkBooking();
        checkDuration();
        checkInvalidInput();
        checkConflicts();
        checkMidnight();

        System.out.printf("Итого: PASS = %d, FAIL = %d%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void checkBooking() {
        BookingRepository repo = new BookingRepository();
        BookingService service = new BookingService(repo);
        check("Свободное окно и отсутствие записи после проверки",
                service.isAvailable("R1", START, END) && repo.findByRoom("R1").isEmpty());

        Booking booking = service.book("B1", "R1", START, END, START);
        check("Бронь с началом ровно в now сохранена",
                repo.findByRoom("R1").equals(List.of(booking))
                        && booking.duration().equals(Duration.ofHours(1)));
    }

    private static void checkDuration() {
        BookingService service = new BookingService(new BookingRepository());
        check("Ровно 15 минут допустимо", service.isAvailable("R1", START, START.plusMinutes(15)));
        checkThrows("На наносекунду короче 15 минут", IllegalArgumentException.class,
                () -> service.isAvailable("R1", START, START.plusMinutes(15).minusNanos(1)));
        check("Ровно 8 ч 48 мин допустимо", service.isAvailable("R1", START, START.plusMinutes(528)));
        checkThrows("На наносекунду дольше 8 ч 48 мин", IllegalArgumentException.class,
                () -> service.isAvailable("R1", START, START.plusMinutes(528).plusNanos(1)));
    }

    private static void checkInvalidInput() {
        BookingRepository repo = new BookingRepository();
        BookingService service = new BookingService(repo);
        checkThrows("Комната не задана", IllegalArgumentException.class,
                () -> service.isAvailable(" ", START, END));
        checkThrows("Окончание не задано", IllegalArgumentException.class,
                () -> service.isAvailable("R1", START, null));
        checkThrows("Текущее время не задано", IllegalArgumentException.class,
                () -> service.book("B1", "R1", START, END, null));
        checkThrows("ID не задан", IllegalArgumentException.class,
                () -> service.book("", "R1", START, END, START));
        checkThrows("Окончание совпадает с началом", IllegalArgumentException.class,
                () -> service.book("B1", "R1", START, START, START));
        checkThrows("Окончание раньше начала", IllegalArgumentException.class,
                () -> service.book("B1", "R1", END, START, START));
        checkThrows("Начало на наносекунду раньше now", IllegalArgumentException.class,
                () -> service.book("B1", "R1", START, END, START.plusNanos(1)));
        check("Ошибочные заявки не сохраняются", repo.findByRoom("R1").isEmpty());
    }

    private static void checkConflicts() {
        BookingRepository repo = new BookingRepository();
        BookingService service = new BookingService(repo);
        service.book("B1", "R1", START, END, START.minusHours(1));

        check("Интервалы соприкасаются в обоих направлениях",
                service.isAvailable("R1", END, END.plusHours(1))
                        && service.isAvailable("R1", START.minusHours(1), START));
        check("Даже пересечение на наносекунду считается конфликтом",
                !service.isAvailable("R1", END.minusNanos(1), END.plusHours(1)));
        check("Вложенный, охватывающий и совпадающий интервалы конфликтуют",
                !service.isAvailable("R1", START.plusMinutes(15), END.minusMinutes(15))
                        && !service.isAvailable("R1", START.minusMinutes(15), END.plusMinutes(15))
                        && !service.isAvailable("R1", START, END));
        check("Другая комната и следующий день доступны",
                service.isAvailable("R2", START, END)
                        && service.isAvailable("R1", START.plusDays(1), END.plusDays(1)));
        checkThrows("Конфликт возвращает ID B1", IllegalStateException.class,
                () -> service.book("B2", "R1", START.plusMinutes(30), END.plusMinutes(30), START),
                "Конфликт с бронью B1");
        check("При конфликте остаётся одна бронь", repo.findByRoom("R1").size() == 1);
    }

    private static void checkMidnight() {
        BookingService service = new BookingService(new BookingRepository());
        LocalDateTime start = START.withHour(23).withMinute(30);
        LocalDateTime end = start.plusHours(1);
        Booking booking = service.book("B3", "R1", start, end, START);
        check("23:30 → 00:30 следующего дня длится 1 час",
                booking.duration().equals(Duration.ofHours(1)));
        check("00:00 → 01:00 следующего дня пересекается с ночной бронью",
                !service.isAvailable("R1", end.minusMinutes(30), end.plusMinutes(30)));
    }

    private static void checkThrows(String name, Class<? extends RuntimeException> expected,
                                    Runnable action) {
        checkThrows(name, expected, action, null);
    }

    private static void checkThrows(String name, Class<? extends RuntimeException> expected,
                                    Runnable action, String message) {
        try {
            action.run();
            check(name, false);
        } catch (RuntimeException error) {
            check(name, expected.isInstance(error)
                    && (message == null || message.equals(error.getMessage())));
        }
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
        } else {
            failed++;
        }
        System.out.println((condition ? "PASS  " : "FAIL  ") + name);
    }
}
