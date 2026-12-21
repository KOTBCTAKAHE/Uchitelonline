package tm.uchitel;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Pupil {
    final String id, name, group, phone;

    Pupil(String id, String name, String group, String phone) {
        this.id = id;
        this.name = name.trim().replaceAll("\\s+", " ");
        this.group = group.toUpperCase(Locale.ROOT);
        this.phone = phone.replaceAll("[ ()-]", "");
    }

    boolean valid() {
        return name.length() >= 2 && name.length() <= 60
            && group.matches("([1-9]|1[0-2])[А-ЯЁA-Z]")
            && phone.matches("\\+?[0-9]{7,15}");
    }

    String key(LocalDate day) { return day + "/" + id; }

    String message(LocalDate day) {
        return day.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) +
            " на занятиях нет ученика: " + name + " (" + group + ").";
    }

    boolean eligible(LocalDate day, LocalDate today, boolean absent, String state) {
        return absent && day.equals(today) && (state.isEmpty() || state.equals("failed"));
    }
}
