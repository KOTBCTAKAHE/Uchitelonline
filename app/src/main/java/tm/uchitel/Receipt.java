package tm.uchitel;

import android.app.*;
import android.content.*;

public class Receipt extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent i) {
        SharedPreferences db = context.getSharedPreferences("journal", 0);
        String key = i.getStringExtra("key");
        int total = i.getIntExtra("total", 1);
        String token = i.getStringExtra("token");
        if (!db.getString("token/"+key,"").equals(token)) return;
        int count = db.getInt("count/"+key, 0) + 1;
        int ok = db.getInt("ok/"+key, 0) + (getResultCode()==Activity.RESULT_OK ? 1 : 0);
        SharedPreferences.Editor edit = db.edit().putInt("count/"+key,count).putInt("ok/"+key,ok);
        if (count == total) edit.putString("sms/"+key, ok==total ? "sent" : ok==0 ? "failed" : "partial");
        edit.apply();
    }
}
