package tm.uchitel;

import android.graphics.*;
import android.hardware.Camera;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.google.zxing.*;
import com.google.zxing.common.*;
import com.google.zxing.qrcode.QRCodeReader;
import java.io.InputStream;
import java.util.*;
import java.util.function.Predicate;

/** Сканер QR: работает без интернета, снимки никуда не сохраняются. */
@SuppressWarnings("deprecation")
final class Scanner implements TextureView.SurfaceTextureListener {
    final Journal a;
    /** Возвращает true, если код подошёл и сканер можно закрыть. */
    final Predicate<String> found;
    final Handler main=new Handler(Looper.getMainLooper());
    FrameLayout overlay;
    TextureView view;
    TextView hint;
    HandlerThread thread;
    Handler worker;
    volatile Camera camera;
    volatile boolean active;

    Scanner(Journal owner,Predicate<String> found) { a=owner; this.found=found; }
    boolean showing() { return overlay!=null; }

    void show(FrameLayout stage) {
        overlay=new FrameLayout(a);
        overlay.setClickable(true);
        overlay.setBackgroundColor(Color.BLACK);
        overlay.setElevation(a.dp(12));
        view=new TextureView(a);
        overlay.addView(view,-1,-1);
        overlay.addView(new Frame(),-1,-1);
        LinearLayout top=a.box(false);
        a.pad(top,16,12);
        TextView title=a.label("Сканировать QR",20,Color.WHITE,true);
        a.grow(top,title);
        top.addView(a.iconButton(R.drawable.close,"Закрыть сканер",0x66000000,Color.WHITE,this::close),a.dp(48),a.dp(48));
        overlay.addView(top,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        LinearLayout bottom=a.box(true);
        a.pad(bottom,16,16);
        hint=a.label("Наведите камеру на код",16,Color.WHITE,true);
        hint.setGravity(Gravity.CENTER);
        a.paint(hint,0x99000000,14);
        a.pad(hint,14,10);
        bottom.addView(hint,-1,-2);
        a.gap(bottom,10);
        bottom.addView(a.button("Выбрать картинку с QR",Color.WHITE,Journal.WOOL,a::pickQr),-1,a.dp(52));
        overlay.addView(bottom,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        stage.addView(overlay,-1,-1);
        view.setSurfaceTextureListener(this);
    }
    void close() {
        pause();
        if(overlay==null) return;
        ViewGroup parent=(ViewGroup)overlay.getParent();
        overlay=null;
        if(parent!=null) parent.removeView((View)view.getParent());
    }
    void resume() { if(showing()&&view.isAvailable()) start(view.getSurfaceTexture()); }
    void pause() {
        if(thread==null) return;
        active=false;
        worker.post(this::release);
        thread.quitSafely();
        // Камеру нужно отпустить до того, как исчезнет поверхность.
        try {thread.join(1500);} catch(InterruptedException e) {Thread.currentThread().interrupt();}
        thread=null;
    }
    void release() {
        Camera c=camera;
        camera=null;
        if(c==null) return;
        try {c.stopPreview();} catch(RuntimeException ignored) {}
        c.release();
    }
    void start(SurfaceTexture surface) {
        if(thread!=null||a.checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED) return;
        active=true;
        thread=new HandlerThread("qr");
        thread.start();
        worker=new Handler(thread.getLooper());
        int turn=a.getWindowManager().getDefaultDisplay().getRotation()*90;
        worker.post(()->open(surface,turn));
    }
    void open(SurfaceTexture surface,int turn) {
        try {
            int id=-1;
            Camera.CameraInfo info=new Camera.CameraInfo();
            for(int i=0;i<Camera.getNumberOfCameras()&&id<0;i++) {
                Camera.getCameraInfo(i,info);
                if(info.facing==Camera.CameraInfo.CAMERA_FACING_BACK) id=i;
            }
            if(id<0) {id=0;Camera.getCameraInfo(0,info);}
            Camera c=Camera.open(id);
            camera=c;
            Camera.Parameters p=c.getParameters();
            Camera.Size best=null;
            for(Camera.Size s:p.getSupportedPreviewSizes())
                if(best==null||score(s)>score(best)) best=s;
            p.setPreviewSize(best.width,best.height);
            p.setPreviewFormat(ImageFormat.NV21);
            List<String> focus=p.getSupportedFocusModes();
            if(focus!=null&&focus.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE)) p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            else if(focus!=null&&focus.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO)) p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO);
            c.setParameters(p);
            boolean front=info.facing==Camera.CameraInfo.CAMERA_FACING_FRONT;
            int angle=front?(360-(info.orientation+turn)%360)%360:(info.orientation-turn+360)%360;
            c.setDisplayOrientation(angle);
            c.setPreviewTexture(surface);
            c.startPreview();
            float w=angle%180==0?best.width:best.height, h=angle%180==0?best.height:best.width;
            main.post(()->crop(w,h));
            next();
        } catch(Exception e) {
            release();
            main.post(()->{if(showing()) hint.setText("Камера недоступна. Выберите картинку с QR.");});
        }
    }
    /** Самый чёткий кадр, но не больше 1920×1080: мелкий код иначе не прочитать. */
    static long score(Camera.Size s) {
        long area=(long)s.width*s.height;
        return area<=1920L*1088?area:-area;
    }
    void crop(float w,float h) {
        if(!showing()) return;
        float vw=view.getWidth(), vh=view.getHeight(), k=Math.max(vw/w,vh/h);
        Matrix m=new Matrix();
        m.setScale(w*k/vw,h*k/vh,vw/2,vh/2);
        view.setTransform(m);
    }
    void next() {
        Camera c=camera;
        if(!active||c==null) return;
        try {
            c.setOneShotPreviewCallback((data,cam)->{
                if(!active) return;
                Camera.Size s=cam.getParameters().getPreviewSize();
                String text=decode(new PlanarYUVLuminanceSource(data,s.width,s.height,0,0,s.width,s.height,false));
                if(text==null) next();
                else main.post(()->accept(text));
            });
        } catch(RuntimeException ignored) {}
    }
    void accept(String text) {
        if(!showing()||!active) return;
        if(found.test(text)) return;
        hint.setText("В этом QR нет списка класса. Наведите на другой код.");
        Handler w=worker;
        if(w!=null) w.postDelayed(this::next,1200);
    }
    static Bitmap encode(String text,int size) throws WriterException {
        Map<EncodeHintType,Object> hints=new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET,"UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION,com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.L);
        BitMatrix m=new com.google.zxing.qrcode.QRCodeWriter().encode(text,BarcodeFormat.QR_CODE,size,size,hints);
        int w=m.getWidth(), h=m.getHeight();
        int[] pixels=new int[w*h];
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) pixels[y*w+x]=m.get(x,y)?0xff000000:0xffffffff;
        return Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
    }
    static String decode(LuminanceSource source) {
        Map<DecodeHintType,Object> hints=new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER,true);
        hints.put(DecodeHintType.CHARACTER_SET,"UTF-8");
        for(Binarizer b:new Binarizer[]{new HybridBinarizer(source),new GlobalHistogramBinarizer(source)}) {
            try {return new QRCodeReader().decode(new BinaryBitmap(b),hints).getText();}
            catch(ReaderException ignored) {}
        }
        return null;
    }
    static String decode(android.content.Context context,Uri uri) throws java.io.IOException {
        BitmapFactory.Options o=new BitmapFactory.Options();
        o.inJustDecodeBounds=true;
        try(InputStream in=context.getContentResolver().openInputStream(uri)) {BitmapFactory.decodeStream(in,null,o);}
        o.inJustDecodeBounds=false;
        o.inSampleSize=1;
        while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>2600) o.inSampleSize*=2;
        Bitmap image;
        try(InputStream in=context.getContentResolver().openInputStream(uri)) {image=BitmapFactory.decodeStream(in,null,o);}
        if(image==null) return null;
        int w=image.getWidth(), h=image.getHeight();
        int[] pixels=new int[w*h];
        image.getPixels(pixels,0,w,0,0,w,h);
        image.recycle();
        // Прозрачный фон картинки считаем белым.
        for(int i=0;i<pixels.length;i++) if(pixels[i]>>>24<128) pixels[i]=0xffffffff;
        return decode(new RGBLuminanceSource(w,h,pixels));
    }
    @Override public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h) { start(s); }
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h) { }
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { pause(); return true; }
    @Override public void onSurfaceTextureUpdated(SurfaceTexture s) { }

    final class Frame extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Frame() {super(a);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas c) {
            float s=Math.min(getWidth(),getHeight())*.78f, x=(getWidth()-s)/2, y=(getHeight()-s)/2, r=a.dp(22);
            Path shade=new Path();
            shade.addRect(0,0,getWidth(),getHeight(),Path.Direction.CW);
            shade.addRoundRect(x,y,x+s,y+s,r,r,Path.Direction.CCW);
            shade.setFillType(Path.FillType.EVEN_ODD);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x80000000);
            c.drawPath(shade,p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(a.dp(3));
            p.setColor(Color.WHITE);
            c.drawRoundRect(x,y,x+s,y+s,r,r,p);
        }
    }
}
