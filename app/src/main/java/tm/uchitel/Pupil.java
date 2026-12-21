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

    String event(LocalDate day,int lesson) {
        return lesson==0?key(day):"lesson"+lesson+"/"+key(day);
    }

    String event(LocalDate day,int shift,int lesson) {
        return "shift"+shift+"/"+event(day,lesson);
    }

    static String template(int lesson) {
        return "{дата} • {смена}-я смена • {имя} ({класс}) — нет "+(lesson==0?"в школе.":"на уроке № {урок}.");
    }

    static boolean validTemplate(String value,boolean school) {
        String rest=value.replace("{смена}","").replace("{имя}","").replace("{класс}","").replace("{дата}","").replace("{урок}","");
        return value.contains("{имя}") && school!=value.contains("{урок}") &&
            !rest.contains("{") && !rest.contains("}");
    }

    String fill(String pattern,LocalDate day,int lesson,int shift) {
        return pattern.replace("{смена}",Integer.toString(shift)).replace("{дата}",day.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")))
            .replace("{класс}",group).replace("{урок}",Integer.toString(lesson)).replace("{имя}",name);
    }

    String message(LocalDate day,int lesson,int shift) { return fill(template(lesson),day,lesson,shift); }

    boolean eligible(LocalDate day, LocalDate today, boolean absent, String state) {
        return absent && day.equals(today) && (state.isEmpty() || state.equals("failed"));
    }
}
