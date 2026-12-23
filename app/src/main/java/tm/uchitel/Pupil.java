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
        if(phone.isEmpty()) return Collections.emptyList();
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
        String first=normalize(phone), other=normalize(second);
        // Телефон не обязателен. Если указан только второй, он становится основным.
        this.phone=first.isEmpty()?other:first;
        this.second=first.isEmpty()?"":other;
    }

    boolean valid() {
        return name.length() >= 2 && name.length() <= 60
            && group.matches("([1-9]|1[0-2])\\p{Lu}")
            && (phone.isEmpty()||numberOK(phone)) && (second.isEmpty()||numberOK(second)&&!phone.equals(second));
    }

    String key(LocalDate day) { return day + "/" + id; }

    String event(LocalDate day,int lesson) {
        return lesson==0?key(day):"lesson"+lesson+"/"+key(day);
    }

    String event(LocalDate day,int shift,int lesson) {
        return "shift"+shift+"/"+event(day,lesson);
    }

    /** Короткие тексты: оба языка вместе с обычной фамилией помещаются в одно SMS. */
    static String template(boolean tm,boolean school) {
        return "{день} {имя} ({класс}): "+(tm?(school?"mekdebe gelmedi":"№ {урок} sapakda ýok"):(school?"нет в школе":"нет на уроке № {урок}"));
    }
    static String template(int lesson) { return template(false,lesson==0); }
    static String oldTemplate(boolean tm,boolean school) {
        return tm?"{дата} • {смена}-nji çalşyk • {имя} ({класс}) — "+(school?"şu gün mekdebe gelmedi.":"№ {урок} sapaga gatnaşmady.")
            :"{дата} • {смена}-я смена • {имя} ({класс}) — нет "+(school?"в школе.":"на уроке № {урок}.");
    }
    /** Общее начало до двоеточия пишем один раз: «23.12 Иванова (7А): нет в школе / mekdebe gelmedi». */
    static String merge(List<String> texts) {
        if(texts.size()!=2) return String.join("\n",texts);
        String a=texts.get(0), b=texts.get(1);
        int same=0;
        while(same<a.length()&&same<b.length()&&a.charAt(same)==b.charAt(same)) same++;
        int cut=a.lastIndexOf(": ",same-1)+2;
        return cut<2||cut>same?a+"\n"+b:a+" / "+b.substring(cut);
    }

    static boolean validTemplate(String value,boolean school) {
        String rest=value.replace("{смена}","").replace("{имя}","").replace("{класс}","").replace("{дата}","").replace("{день}","").replace("{урок}","");
        return value.contains("{имя}") && school!=value.contains("{урок}") &&
            !rest.contains("{") && !rest.contains("}");
    }

    String fill(String pattern,LocalDate day,int lesson,int shift) {
        return pattern.replace("{смена}",Integer.toString(shift)).replace("{день}",day.format(DateTimeFormatter.ofPattern("dd.MM"))).replace("{дата}",day.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")))
            .replace("{класс}",group).replace("{урок}",Integer.toString(lesson)).replace("{имя}",name);
    }

    String message(LocalDate day,int lesson,int shift) { return fill(template(lesson),day,lesson,shift); }

    boolean eligible(LocalDate day, LocalDate today, boolean absent, String state) {
        return absent && day.equals(today) && (state.isEmpty() || state.equals("failed"));
    }
}
