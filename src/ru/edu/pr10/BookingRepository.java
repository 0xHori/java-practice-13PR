package ru.edu.pr10;

import java.util.ArrayList;
import java.util.List;

public class BookingRepository {
    private final List<Booking> data = new ArrayList<>();

    public synchronized void save(Booking booking) {
        data.add(booking);
    }

    public synchronized List<Booking> findByRoom(String room) {
        return data.stream().filter(booking -> booking.roomId().equals(room)).toList();
    }
}
