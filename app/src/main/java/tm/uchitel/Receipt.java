package tm.uchitel;

import android.app.*;
import android.content.*;

public class Receipt extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent i) {
        SharedPreferences db = context.getSharedPreferences("journal", 0);
        java.util.List<String> keys=i.getStringArrayListExtra("keys");
        if(keys==null) keys=java.util.Collections.singletonList(i.getStringExtra("key"));
        for(String key:keys) update(db,key,i);
    }
    private void update(SharedPreferences db,String key,Intent i) {
        int total = i.getIntExtra("total", 1);
        String token = i.getStringExtra("token");
        if (!db.getString("token/"+key,"").equals(token)) return;
        int count = db.getInt("count/"+key, 0) + 1;
        int ok = db.getInt("ok/"+key, 0) + (getResultCode()==Activity.RESULT_OK ? 1 : 0);
        SharedPreferences.Editor edit = db.edit().putInt("count/"+key,count).putInt("ok/"+key,ok);
        if(getResultCode()!=Activity.RESULT_OK) edit.putString("error/"+key,explain(getResultCode()));
        if (count == total) edit.putString("sms/"+key, ok==total ? "sent" : ok==0 ? "failed" : "partial");
        edit.apply();
    }
    static String explain(int code) {
        return switch(code) {
            case 2 -> "Радиомодуль выключен";
            case 3 -> "Пустое сообщение";
            case 4 -> "Нет сети";
            case 5 -> "Достигнут лимит SMS";
            case 6,7 -> "Отправка на короткий номер запрещена";
            case 1 -> "Сбой отправки. Проверьте сеть и баланс";
            default -> "Ошибка SMS, код "+code;
        };
    }
}
