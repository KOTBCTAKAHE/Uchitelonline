package tm.uchitel;

import java.util.*;
import org.json.*;

/**
 * Файл со списком классов, формат uchitel-class, версия 1:
 * {"format":"uchitel-class","version":1,"classes":[{"class":"7А","pupils":[{"name":"…","phone":"…","phone2":"…"}]}]}
 * phone2 необязателен. Ученик узнаётся по имени и классу: его отметки сохраняются, меняются только телефоны.
 */
final class ClassFile {
    static final String FORMAT="uchitel-class";
    static final int VERSION=1;
    final List<Pupil> added=new ArrayList<>(), updated=new ArrayList<>();
    final List<String> problems=new ArrayList<>();
    final Set<String> groups=new LinkedHashSet<>();
    int same;

    /** Латинские буквы, похожие на русские: «7A» и «7А» — один класс. */
    static String lookalike(String group) {
        String latin="ABCEHKMOPTXY", russian="АВСЕНКМОРТХУ";
        StringBuilder out=new StringBuilder();
        for(char c:group.toUpperCase(Locale.ROOT).toCharArray()) {
            int i=latin.indexOf(c);
            out.append(i<0?c:russian.charAt(i));
        }
        return out.toString();
    }
    static String text(JSONObject o,String key) {
        return o.isNull(key)?"":o.opt(key).toString().trim();
    }
    static String identity(Pupil p) {
        return lookalike(p.group)+"/"+p.name.toLowerCase(Locale.ROOT).replace('ё','е');
    }

    static ClassFile parse(String json,List<Pupil> current) throws JSONException {
        JSONObject root=new JSONObject(json.startsWith("\ufeff")?json.substring(1):json);
        if(!FORMAT.equals(root.optString("format"))) throw new JSONException("В файле нет \"format\": \""+FORMAT+"\"");
        if(root.optInt("version")!=VERSION) throw new JSONException("Поддерживается только \"version\": "+VERSION);
        JSONArray classes=root.optJSONArray("classes");
        if(classes==null) throw new JSONException("В файле нет списка \"classes\"");
        ClassFile result=new ClassFile();
        Map<String,String> known=new HashMap<>();
        Map<String,List<Pupil>> existing=new HashMap<>();
        for(Pupil p:current) {
            known.putIfAbsent(lookalike(p.group),p.group);
            existing.computeIfAbsent(identity(p),k->new ArrayList<>()).add(p);
        }
        Set<String> seen=new HashSet<>();
        for(int i=0;i<classes.length();i++) {
            JSONObject item=classes.optJSONObject(i);
            String written=item==null?"":text(item,"class").replaceAll("[\\s\"«»-]","").toUpperCase(Locale.ROOT);
            JSONArray pupils=item==null?null:item.optJSONArray("pupils");
            if(!written.matches("([1-9]|1[0-2])[А-ЯЁA-Z]")) {result.problems.add("Класс № "+(i+1)+": укажите, например, \"7А\"");continue;}
            if(pupils==null) {result.problems.add(written+": нет списка \"pupils\"");continue;}
            String group=known.computeIfAbsent(lookalike(written),k->written);
            for(int n=0;n<pupils.length();n++) {
                JSONObject row=pupils.optJSONObject(n);
                String where=group+", № "+(n+1);
                if(row==null) {result.problems.add(where+": неверная запись");continue;}
                String name=text(row,"name");
                if(!name.isEmpty()) where+=" "+name;
                Pupil p=new Pupil(UUID.randomUUID().toString(),name,group,text(row,"phone"),text(row,"phone2"));
                if(p.name.length()<2||p.name.length()>60) {result.problems.add(where+": имя от 2 до 60 символов");continue;}
                if(!Pupil.numberOK(p.phone)) {result.problems.add(where+": проверьте phone");continue;}
                if(!p.second.isEmpty()&&(!Pupil.numberOK(p.second)||p.second.equals(p.phone))) {result.problems.add(where+": проверьте phone2");continue;}
                if(!seen.add(identity(p))) {result.problems.add(where+": повторяется в файле");continue;}
                List<Pupil> matches=existing.getOrDefault(identity(p),Collections.emptyList());
                if(matches.size()>1) {result.problems.add(where+": в журнале несколько таких учеников");continue;}
                result.groups.add(group);
                if(matches.isEmpty()) {result.added.add(p);continue;}
                Pupil old=matches.get(0);
                // Второй номер без phone2 в файле не стираем.
                String second=p.second.isEmpty()&&!old.second.equals(p.phone)?old.second:p.second;
                if(old.phone.equals(p.phone)&&old.second.equals(second)) result.same++;
                else result.updated.add(new Pupil(old.id,old.name,old.group,p.phone,second));
            }
        }
        return result;
    }
    int changes() {return added.size()+updated.size();}

    static String sample() {
        return "{\n  \"format\": \"uchitel-class\",\n  \"version\": 1,\n  \"classes\": [\n"+
            "    {\n      \"class\": \"7А\",\n      \"pupils\": [\n"+
            "        { \"name\": \"Аманов Батыр\", \"phone\": \"+99361000001\", \"phone2\": \"+99362000001\" },\n"+
            "        { \"name\": \"Атаева Огулджан\", \"phone\": \"+99361000002\" }\n      ]\n    },\n"+
            "    {\n      \"class\": \"8Б\",\n      \"pupils\": [\n"+
            "        { \"name\": \"Бердыев Мерген\", \"phone\": \"+99361000003\" }\n      ]\n    }\n  ]\n}\n";
    }
}
