package tm.uchitel;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class Pupil {
    final String id, name, group, phone, second;
    static String normalize(String input) {
        String n=input.replaceAll("[\\s()\\u00a0-]","");
        if(n.equals("+993")) return "";
        if(n.matches("993[0-9]{8}")) return "+"+n;
        if(n.matches("8[67][0-9]{7}")) return "+993"+n.substring(1);
        if(n.matches("[0-9]{8}")) return "+993"+n;
        return n;
    }
    List<String> numbers() {
        return second.isEmpty()?Collections.singletonList(phone):Arrays.asList(phone,second);
    }
    static boolean numberOK(String n) {
        return n.matches("\\+?[0-9]{7,15}") && (!n.startsWith("+993")||n.length()==12);
    }

    Pupil(String id, String name, String group, String phone) {
        this(id,name,group,phone,"");
    }
    Pupil(String id,String name,String group,String phone,String second) {
        this.id = id;
        this.name = name.trim().replaceAll("\\s+", " ");
        this.group = group.toUpperCase(Locale.ROOT);
        this.phone=normalize(phone);
        this.second=normalize(second);
    }

    boolean valid() {
        return name.length() >= 2 && name.length() <= 60
            && group.matches("([1-9]|1[0-2])[А-ЯЁA-Z]")
            && numberOK(phone) && (second.isEmpty()||numberOK(second)&&!phone.equals(second));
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
