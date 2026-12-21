package tm.uchitel;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import androidx.core.content.FileProvider;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Updates {
    static final int PERMISSION=324;
    static final String REPO="KOTBCTAKAHE/Uchitelonline";
    static final String API="https://api.github.com/repos/"+REPO+"/releases/latest";
    static final String ROOT="https://github.com/"+REPO+"/releases/download/";
    static final int MAX=50*1024*1024;
    final Journal a;
    final PackageManager pm;
    final PackageInfo current;
    final File apk;
    boolean busy;
    String pendingHash;

    Updates(Journal activity) {
        a=activity;
        pm=a.getPackageManager();
        try { current=pm.getPackageInfo(a.getPackageName(),PackageManager.GET_SIGNATURES); }
        catch(PackageManager.NameNotFoundException e) { throw new IllegalStateException(e); }
        apk=new File(new File(a.getCacheDir(),"updates"),"Uchitel.apk");
    }
    void panel(LinearLayout view) {
        view.removeAllViews();
        LinearLayout card=a.card();
        LinearLayout head=a.box(false);
        android.widget.ImageView badge=a.art(R.drawable.update);
        badge.setColorFilter(a.BLUE);
        badge.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        a.paint(badge,a.TINT,14);
        head.addView(badge,a.dp(42),a.dp(42));
        a.gap(head,14);
        LinearLayout text=a.box(true);
        text.addView(a.label("Учитель онлайн "+current.versionName,16,a.INK,true));
        a.gap(text,2);
        text.addView(a.label("Журнал работает без интернета",13,a.MUTED,false));
        a.grow(head,text);
        card.addView(head);
        a.gap(card,14);
        card.addView(a.button("Проверить обновления",a.PRIMARY,a.WHITE,()->check(true)));
        Switch auto=new Switch(a);
        auto.setText("Проверять раз в сутки");
        auto.setTextSize(15);
        auto.setTextColor(a.INK);
        auto.setChecked(a.db.getBoolean("autoCheck",true));
        auto.setOnCheckedChangeListener((v,on)->a.db.edit().putBoolean("autoCheck",on).apply());
        a.pad(auto,2,14);
        card.addView(auto);
        card.addView(a.label("На GitHub отправляется только запрос о выпуске. Списки учеников и номера остаются на телефоне.",13,a.MUTED,false));
        view.addView(card);
    }
    static HttpsURLConnection connect(String address) throws IOException {
        for(int i=0;i<5;i++) {
            URL url=new URL(address);
            String host=url.getHost();
            if(!url.getProtocol().equals("https") || !(host.equals("github.com")||host.equals("api.github.com")||host.endsWith(".githubusercontent.com")))
                throw new IOException("Unexpected source");
            HttpsURLConnection c=(HttpsURLConnection)url.openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(12000);
            c.setReadTimeout(25000);
            c.setRequestProperty("User-Agent","UchitelOnline-Android");
            int code=c.getResponseCode();
            if(code==200) return c;
            String location=c.getHeaderField("Location");
            c.disconnect();
            if(code<300||code>=400||location==null) throw new IOException("HTTP "+code);
            address=new URL(url,location).toString();
        }
        throw new IOException("Redirect limit");
    }
    static void fetch(String url,OutputStream dest,long limit) throws IOException {
        HttpsURLConnection c=connect(url);
        try(InputStream in=c.getInputStream()) {
            byte[] buf=new byte[16384];
            int n;
            while((n=in.read(buf))!=-1) {
                if((limit-=n)<0) throw new IOException("Too large");
                dest.write(buf,0,n);
            }
        } finally { c.disconnect(); }
    }
    boolean alive() { return !a.isFinishing()&&!a.isDestroyed(); }
    void check(boolean manual) {
        if(busy) { if(manual) a.toast("Проверка уже идёт"); return; }
        long now=System.currentTimeMillis();
        if(!manual&&(!a.db.getBoolean("autoCheck",true)||now-a.db.getLong("checked",0)<86400000)) return;
        busy=true;
        if(manual) a.toast("Проверяем GitHub…");
        new Thread(()->{
            try {
                ByteArrayOutputStream data=new ByteArrayOutputStream();
                fetch(API,data,1024*1024);
                JSONObject release=new JSONObject(data.toString("UTF-8"));
                String tag=release.getString("tag_name");
                if(release.optBoolean("draft")||release.optBoolean("prerelease")) throw new IOException();
                boolean newer=Versions.newer(tag,current.versionName);
                JSONArray files=release.getJSONArray("assets");
                for(int i=0;i<files.length();i++) {
                    JSONObject file=files.getJSONObject(i);
                    if(!"Uchitel.apk".equals(file.getString("name"))) continue;
                    String address=ROOT+tag+"/Uchitel.apk";
                    String digest=file.getString("digest");
                    long bytes=file.getLong("size");
                    if(!address.equals(file.getString("browser_download_url"))||!digest.matches("sha256:[a-f0-9]{64}")||bytes<=0||bytes>MAX)
                        throw new IOException();
                    a.db.edit().putLong("checked",now).apply();
                    a.runOnUiThread(()->{
                        busy=false;
                        if(!alive()) return;
                        if(!newer) { if(manual) a.toast("Установлена последняя версия"); return; }
                        new Panel.Builder(a).icon(R.drawable.update).setTitle("Доступна версия "+tag.substring(1))
                            .setMessage("Скачать обновление с GitHub ("+((bytes+1023)/1024)+" КБ)? После проверки файла Android попросит подтвердить установку.")
                            .setNegativeButton("Позже",null)
                            .setPositiveButton("Скачать",(d,w)->download(address,digest.substring(7),bytes)).show();
                    });
                    return;
                }
                throw new IOException();
            } catch(Exception e) {
                a.runOnUiThread(()->{busy=false;if(manual&&alive()) a.toast("Не удалось проверить релиз. Проверьте доступ к GitHub.");});
            }
        }).start();
    }
    @SuppressWarnings("deprecation")
    boolean valid(String expected) throws Exception {
        MessageDigest sha=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(apk)) {
            byte[] b=new byte[16384];
            int n;
            while((n=in.read(b))!=-1) sha.update(b,0,n);
        }
        StringBuilder hex=new StringBuilder();
        for(byte b:sha.digest()) hex.append(String.format(Locale.ROOT,"%02x",b&255));
        if(!hex.toString().equals(expected)) return false;
        PackageInfo info=pm.getPackageArchiveInfo(apk.getPath(),PackageManager.GET_SIGNATURES);
        return info!=null&&info.packageName.equals(current.packageName)&&info.versionCode>current.versionCode
            &&current.signatures!=null&&current.signatures.length>0&&Arrays.equals(info.signatures,current.signatures);
    }
    void download(String address,String hash,long size) {
        if(busy) return;
        busy=true;
        a.toast("Скачиваем и проверяем APK…");
        new Thread(()->{
            try {
                apk.getParentFile().mkdirs();
                try(OutputStream out=new FileOutputStream(apk)) {fetch(address,out,size);}
                if(apk.length()!=size||!valid(hash)) throw new IOException();
                a.runOnUiThread(()->{
                    busy=false;
                    if(!alive()) return;
                    pendingHash=hash;
                    if(pm.canRequestPackageInstalls()) install();
                    else new Panel.Builder(a).icon(R.drawable.update).setTitle("Разрешение Android")
                        .setMessage("Разрешите «Учитель онлайн» устанавливать приложения из этого источника и вернитесь назад.")
                        .setNegativeButton("Отмена",null)
                        .setPositiveButton("Открыть настройки",(d,i)->{
                            try { a.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:"+a.getPackageName())),PERMISSION); }
                            catch(RuntimeException e) {a.toast("Не удалось открыть настройки установки");}
                        }).show();
                });
            } catch(Exception e) {
                apk.delete();
                a.runOnUiThread(()->{busy=false;if(alive()) a.toast("Не удалось скачать или проверить обновление. Установка отменена.");});
            }
        }).start();
    }
    void resumeInstall() {
        if(pendingHash==null||!pm.canRequestPackageInstalls()) {a.toast("Повторите проверку, когда разрешите установку");return;}
        new Thread(()->{
            try {
                if(!valid(pendingHash)) throw new IOException();
                a.runOnUiThread(()->{if(alive())install();});
            } catch(Exception e) {a.runOnUiThread(()->a.toast("Не удалось проверить APK"));}
        }).start();
    }
    void install() {
        try {
            Uri uri=FileProvider.getUriForFile(a,a.getPackageName()+".updates",apk);
            a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        } catch(RuntimeException e) { a.toast("Не удалось открыть установщик Android"); }
    }
}
