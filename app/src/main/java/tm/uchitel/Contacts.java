package tm.uchitel;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import java.util.*;
import java.util.function.Consumer;

/**
 * Имена родителей из контактов телефона. Хранятся только в памяти и только для номеров из журнала:
 * в журнал, резервную копию и SMS они не попадают.
 */
final class Contacts {
    final Journal a;
    volatile Map<String,String> names=Collections.emptyMap();
    Contacts(Journal owner) { a=owner; }

    /** «8 61 23-45-67», «+993 61 234567» и «61234567» — один и тот же номер. */
    static String key(String number) {
        String n=number.replaceAll("[^0-9+]","");
        if(n.startsWith("00")) n="+"+n.substring(2);
        return Pupil.normalize(n).replace("+","");
    }
    boolean allowed() { return a.checkSelfPermission(Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED; }
    String name(String number) { return names.getOrDefault(key(number),""); }
    /** Имя и номер, а если контакта нет — только номер. */
    String full(String number) {
        String name=name(number);
        return name.isEmpty()?number:name+" · "+number;
    }
    void load(Runnable changed) {
        if(!allowed()) {
            if(!names.isEmpty()) {names=Collections.emptyMap();changed.run();}
            return;
        }
        Set<String> wanted=new HashSet<>();
        for(Pupil p:a.pupils) for(String n:p.numbers()) wanted.add(key(n));
        Thread t=new Thread(()->{
            Map<String,String> found=new HashMap<>();
            try(Cursor c=a.getContentResolver().query(Phone.CONTENT_URI,new String[]{Phone.NUMBER,Phone.DISPLAY_NAME},null,null,Phone.DISPLAY_NAME)) {
                while(c!=null&&c.moveToNext()) {
                    String number=c.getString(0), name=c.getString(1);
                    if(number==null||name==null||name.trim().isEmpty()) continue;
                    String k=key(number);
                    // Контакт без имени Android называет самим номером.
                    if(wanted.contains(k)&&!key(name).equals(k)) found.putIfAbsent(k,name.trim());
                }
            } catch(RuntimeException e) {return;}
            a.runOnUiThread(()->{
                if(a.isDestroyed()||found.equals(names)) return;
                names=found;
                changed.run();
            });
        },"contacts");
        t.start();
    }
}
