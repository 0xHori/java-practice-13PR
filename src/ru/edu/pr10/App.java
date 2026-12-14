package ru.edu.pr10;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public final class App {
    private static final String DEMO_ROOM = "R1";
    private static final LocalDateTime DEMO_START = LocalDateTime.of(2026, 10, 1, 10, 0);
    private static final LocalDateTime DEMO_END = DEMO_START.plusHours(1);
    private static final LocalDateTime DEMO_NOW = DEMO_START.minusHours(1);
    private static final String[] DEFAULT_ARGS = {
            "B2", DEMO_ROOM, DEMO_END.toString(), DEMO_END.plusHours(1).toString(),
            DEMO_NOW.toString()
    };

    private App() {
    }

    public static void main(String[] args) {
        String[] input = args.length == 0 ? DEFAULT_ARGS : args;
        if (input.length != 5) {
            printUsage();
            System.exit(1);
            return;
        }

        try {
            LocalDateTime start = LocalDateTime.parse(input[2]);
            LocalDateTime end = LocalDateTime.parse(input[3]);
            LocalDateTime now = LocalDateTime.parse(input[4]);

            BookingService service = new BookingService(new BookingRepository());
            service.book("B1", DEMO_ROOM, DEMO_START, DEMO_END, DEMO_NOW);
            Booking booking = service.book(input[0], input[1], start, end, now);

            System.out.printf("Бронь %s сохранена: %s, %s — %s%n",
                    booking.id(), booking.roomId(), booking.start(), booking.end());
        } catch (DateTimeParseException error) {
            System.err.println("Некорректная дата или время: " + error.getParsedString());
            printUsage();
            System.exit(1);
        } catch (IllegalArgumentException | IllegalStateException error) {
            System.err.println(error.getMessage());
            System.exit(1);
        }
    }

    private static void printUsage() {
        System.err.println("Формат: App <id> <room> <start> <end> <now>");
        System.err.println("Дата и время: 2026-10-01T11:00");
    }
}
