package tm.uchitel;

import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;

/**
 * Видеоинструкция: анимированный ролик внутри приложения.
 * Показывается при первом запуске, пересмотреть можно в «Настройки» → «Видеоинструкция».
 * Рисуется кодом, поэтому не увеличивает размер APK и работает без интернета.
 */
final class Tour {
    static final String SEEN="tourSeen";
    static final String[] TITLES={
        "Учитель онлайн за 1 минуту",
        "1. Добавьте учеников",
        "2. Составьте расписание",
        "3. Отмечайте одним нажатием",
        "4. Или проведите перекличку",
        "5. Другие отметки — «⋯»",
        "6. Ошиблись? Отмените",
        "7. Сообщите родителям",
        "8. История и аналитика",
        "Готово!"};
    static final String[] TEXTS={
        "Короткая инструкция: как добавить учеников, отметить отсутствующих и сообщить родителям.",
        "«Классы» → «＋ Ученик». Впишите фамилию и имя, класс, букву и телефон родителя. Кнопка «Ещё» сразу откроет следующего ученика.",
        "«Настройки» → «Расписание классов». Укажите класс для каждого урока — во время урока журнал сам откроет нужный класс.",
        "Нажмите на зелёное «Здесь» — ученик станет «Нет в школе». Нажмите ещё раз — снова «Здесь».",
        "Кнопка «Перекличка» показывает учеников по одному. Нажимайте «Здесь» или «Нет» — следующий появится сам.",
        "Кнопка «⋯» рядом с учеником: пропуск одного урока, опоздание или «пришёл с урока…».",
        "После каждой отметки внизу появляется «Отменить». Нажмите — и всё вернётся как было.",
        "Когда есть отсутствующие, внизу появится «Проверить SMS». Лишние сообщения снимите галочкой и нажмите «Отправить».",
        "В «Истории» видно, кто отсутствовал в любой день. В «Аналитике» — кто чаще пропускает за месяц.",
        "Пересмотреть инструкцию можно в любой момент: «Настройки» → «Видеоинструкция»."};
    static final int[] LENGTH={4500,8500,8000,7000,7500,7500,7000,8000,8000,6000};
    static final String[] NAMES={"Аманов Батыр","Атаева Огулджан","Бердыев Мерген","Гельдыева Айна","Довлетов Сердар"};

    final Journal a;
    FrameLayout overlay;
    Screen screen;
    Bars bars;
    TextView step,title,body,play,next;
    int scene;
    float time;
    boolean paused;

    Tour(Journal owner) { a=owner; }

    void show(FrameLayout stage) {
        if(overlay!=null) return;
        overlay=new FrameLayout(a);
        overlay.setClickable(true);
        overlay.setBackgroundColor(a.PAPER);
        LinearLayout column=a.box(true);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(a.dp(18),a.dp(14),a.dp(18),a.dp(14));
        bars=new Bars();
        column.addView(bars,-1,a.dp(4));
        a.gap(column,10);
        LinearLayout top=a.box(false);
        step=a.label("",14,a.MUTED,true);
        a.grow(top,step);
        TextView skip=a.button("Пропустить",a.TILE,a.BLUE,this::close);
        skip.setTextSize(14);
        a.pad(skip,14,4);
        skip.setMinHeight(a.dp(40));
        top.addView(skip);
        column.addView(top);
        a.gap(column,8);
        screen=new Screen();
        screen.setContentDescription("Видеоинструкция");
        screen.setOnClickListener(v->toggle());
        column.addView(screen,new LinearLayout.LayoutParams(-1,0,1));
        a.gap(column,12);
        title=a.title("",22);
        title.setGravity(Gravity.CENTER);
        column.addView(title,-1,-2);
        a.gap(column,6);
        body=a.label("",16,a.MUTED,false);
        body.setGravity(Gravity.CENTER);
        body.setLineSpacing(a.dp(3),1);
        body.setMinLines(3);
        column.addView(body,-1,-2);
        a.gap(column,12);
        LinearLayout controls=a.box(false);
        TextView back=a.button("‹",a.CARD,a.BLUE,()->go(scene-1));
        back.setTextSize(22);
        back.setContentDescription("Предыдущий шаг");
        controls.addView(back,a.dp(56),a.dp(52));
        a.gap(controls,8);
        play=a.button("❚❚",a.CARD,a.BLUE,this::toggle);
        play.setTextSize(16);
        controls.addView(play,a.dp(56),a.dp(52));
        a.gap(controls,8);
        next=a.button("Далее  ›",a.PRIMARY,a.WHITE,()->{if(scene==TITLES.length-1)close();else go(scene+1);});
        next.setTextSize(16);
        a.grow(controls,next);
        next.getLayoutParams().height=a.dp(52);
        column.addView(controls);
        a.gap(column,10);
        TextView mark=a.label("Создано Самуэлем",12,a.MUTED,true);
        mark.setAlpha(.7f);
        column.addView(mark,-2,-2);
        overlay.addView(column,-1,-1);
        stage.addView(overlay,-1,-1);
        overlay.setAlpha(0f);
        overlay.animate().alpha(1).setDuration(250).start();
        go(0);
    }
    void go(int index) {
        scene=Math.max(0,Math.min(TITLES.length-1,index));
        time=0;
        step.setText("Шаг "+(scene+1)+" из "+TITLES.length);
        title.setText(TITLES[scene]);
        body.setText(TEXTS[scene]);
        next.setText(scene==TITLES.length-1?"Начать работу":"Далее  ›");
        title.setAlpha(0);body.setAlpha(0);
        title.animate().alpha(1).setDuration(260).start();
        body.animate().alpha(1).setStartDelay(80).setDuration(300).start();
        screen.announceForAccessibility(TITLES[scene]+". "+TEXTS[scene]);
        setPaused(false);
        screen.invalidate();
    }
    void toggle() { setPaused(!paused); }
    void setPaused(boolean value) {
        paused=value;
        play.setText(paused?"▶":"❚❚");
        play.setContentDescription(paused?"Продолжить":"Пауза");
        screen.last=0;
        screen.invalidate();
    }
    void close() {
        a.db.edit().putBoolean(SEEN,true).apply();
        if(overlay==null) return;
        FrameLayout gone=overlay;
        overlay=null;
        gone.animate().alpha(0).setDuration(220).withEndAction(()->{
            if(gone.getParent() instanceof ViewGroup) ((ViewGroup)gone.getParent()).removeView(gone);
        }).start();
    }
    boolean showing() { return overlay!=null; }

    // ---------- Полоски прогресса ----------
    final class Bars extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Bars(){super(a);}
        @Override protected void onDraw(Canvas c) {
            int n=TITLES.length;
            float gap=a.dp(4), w=(getWidth()-gap*(n-1))/n, h=getHeight();
            for(int i=0;i<n;i++) {
                float x=i*(w+gap);
                p.setColor(a.dark?0xff2c3545:0xffd9dfea);
                c.drawRoundRect(x,0,x+w,h,h/2,h/2,p);
                float f=i<scene?1:i>scene?0:Math.min(1,time/LENGTH[scene]);
                if(f>0) {p.setColor(a.BLUE);c.drawRoundRect(x,0,x+w*f,h,h/2,h/2,p);}
            }
        }
    }

    // ---------- Сам «ролик» ----------
    final class Screen extends View {
        final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG), ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Typeface bold=Typeface.create("sans-serif-medium",Typeface.NORMAL), heavy=Typeface.DEFAULT_BOLD;
        long last;
        float ox,oy,u;
        Screen(){super(a);}

        @Override protected void onDraw(Canvas c) {
            long now=SystemClock.uptimeMillis();
            if(!paused&&last!=0) time+=now-last;
            last=paused?0:now;
            if(time>=LENGTH[scene]) {
                if(scene<TITLES.length-1) {go(scene+1);return;}
                time=LENGTH[scene];
                setPaused(true);
            }
            bars.invalidate();
            float t=time/LENGTH[scene];
            // Телефон: 100×200 условных единиц
            float h=getHeight(), w=getWidth();
            float[] cam=camera(t,Math.min(h/212f,w/112f),w/104f);
            u=cam[2];
            float pw=100*u, ph=200*u;
            ox=place(w,cam[0],100); oy=place(h,cam[1],200);
            c.save();
            window.reset();
            window.addRoundRect(0,0,w,h,a.dp(22),a.dp(22),Path.Direction.CW);
            c.clipPath(window);
            fill.setColor(a.dark?0xff141a24:0xffe4eaf5);
            c.drawRect(0,0,w,h,fill);
            fill.setColor(a.dark?0xff05070b:0xff1b2030);
            fill.setShadowLayer(a.dp(10),0,a.dp(4),0x33000000);
            c.drawRoundRect(ox-4*u,oy-4*u,ox+pw+4*u,oy+ph+4*u,15*u,15*u,fill);
            fill.clearShadowLayer();
            c.save();
            Path clip=new Path();
            clip.addRoundRect(ox,oy,ox+pw,oy+ph,11*u,11*u,Path.Direction.CW);
            c.clipPath(clip);
            fill.setColor(a.PAPER);
            c.drawRect(ox,oy,ox+pw,oy+ph,fill);
            switch(scene) {
                case 0 -> intro(c,t);
                case 1 -> pupils(c,t);
                case 2 -> timetable(c,t);
                case 3 -> marks(c,t);
                case 4 -> rollCall(c,t);
                case 5 -> more(c,t);
                case 6 -> undo(c,t);
                case 7 -> sms(c,t);
                case 8 -> history(c,t);
                default -> finish(c,t);
            }
            c.restore();
            c.restore();
            if(!paused) postInvalidateOnAnimation();
        }

        // ----- камера: приближает место, куда нажимает палец -----
        final Path window=new Path();
        // {время, центр x, центр y, приближение}; 0 — телефон целиком, 1 — во всю ширину
        final float[][][] shots={
            {{0,50,106,.9f}},
            {{0,50,100,0},{.1f,70,40,1.15f},{.2f,70,40,1.15f},{.3f,50,122,1},{.6f,50,132,1},{.74f,55,165,1.1f},{.8f,55,165,1.1f},{.9f,50,55,1.1f}},
            {{0,50,100,0},{.07f,48,50,1.15f},{.13f,48,50,1.15f},{.26f,50,98,1},{.36f,52,112,1.05f},{.56f,52,126,1.05f},{.72f,52,148,1.05f},{.84f,52,148,1.05f},{.97f,50,100,0}},
            {{0,50,100,0},{.16f,58,95,1.2f},{.42f,58,95,1.2f},{.52f,58,122,1.2f},{.95f,58,122,1.2f}},
            {{0,50,100,0},{.1f,50,70,1.1f},{.16f,50,70,1.1f},{.28f,50,76,.9f}},
            {{0,50,100,0},{.12f,60,105,1.2f},{.23f,60,105,1.2f},{.36f,50,145,1.05f},{.66f,50,145,1.05f},{.8f,55,108,1.1f}},
            {{0,50,100,0},{.12f,60,80,1.2f},{.24f,60,80,1.2f},{.4f,50,155,1.02f},{.62f,50,155,1.02f},{.76f,50,110,1}},
            {{0,50,100,0},{.12f,50,165,1.15f},{.22f,50,165,1.15f},{.35f,50,100,1},{.5f,50,110,1},{.64f,55,165,1.1f},{.73f,55,165,1.1f},{.86f,50,112,1.05f}},
            {{0,50,100,0},{.1f,50,75,1},{.32f,50,85,1},{.42f,55,165,1.05f},{.5f,55,165,1.05f},{.62f,50,85,1}},
            {{0,50,98,.95f}}};
        float[] camera(float t,float whole,float close) {
            float[][] path=shots[scene];
            float[] from=path[0], to=from;
            for(float[] key:path) {to=key;if(t<=key[0])break;from=key;}
            float m=to==from?1:span(t,from[0],to[0]);
            float z0=from[3]==0?whole:Math.max(whole,close*from[3]), z1=to[3]==0?whole:Math.max(whole,close*to[3]);
            return new float[]{from[1]+(to[1]-from[1])*m,from[2]+(to[2]-from[2])*m,z0+(z1-z0)*m};
        }
        /** Смещение телефона так, чтобы нужная точка была в центре, но без пустоты по краям. */
        float place(float view,float center,float size) {
            float full=(size+12)*u;
            if(full<=view) return (view-size*u)/2;
            return Math.max(view-(size+6)*u,Math.min(6*u,view/2-center*u));
        }

        // ----- помощники в условных единицах -----
        float X(float x){return ox+x*u;}
        float Y(float y){return oy+y*u;}
        void rect(Canvas c,float x,float y,float w,float h,float r,int color) {
            fill.setColor(color);
            c.drawRoundRect(X(x),Y(y),X(x+w),Y(y+h),r*u,r*u,fill);
        }
        void dot(Canvas c,float x,float y,float r,int color) {
            fill.setColor(color);
            c.drawCircle(X(x),Y(y),r*u,fill);
        }
        void text(Canvas c,String s,float x,float y,float size,int color,boolean strong,Paint.Align align) {
            ink.setColor(color);
            ink.setTextSize(size*u);
            ink.setTypeface(strong?bold:Typeface.DEFAULT);
            ink.setTextAlign(align);
            c.drawText(s,X(x),Y(y),ink);
        }
        void text(Canvas c,String s,float x,float y,float size,int color,boolean strong) {
            text(c,s,x,y,size,color,strong,Paint.Align.LEFT);
        }
        void center(Canvas c,String s,float x,float y,float w,float h,float size,int color,boolean strong) {
            ink.setTextSize(size*u);
            text(c,s,x+w/2,y+h/2-(ink.ascent()+ink.descent())/2/u,size,color,strong,Paint.Align.CENTER);
        }
        float clamp(float v){return Math.max(0,Math.min(1,v));}
        float ease(float v){v=clamp(v);return v*v*(3-2*v);}
        float span(float t,float from,float to){return ease((t-from)/(to-from));}
        int alpha(int color,float f){return (Math.round(((color>>>24)&255)*clamp(f))<<24)|(color&0xffffff);}
        String typed(String s,float t,float from,float to){
            int n=Math.round(s.length()*clamp((t-from)/(to-from)));
            return s.substring(0,n);
        }

        /** Палец: keys = {время, x, y}. В каждое время — нажатие. */
        void finger(Canvas c,float t,float[][] keys) {
            float first=keys[0][0];
            if(t<first-0.32f) return;
            float x=keys[0][1], y=keys[0][2], press=0, ripple=-1, fade=1;
            if(t<first-0.14f) {
                float m=span(t,first-0.32f,first-0.14f);
                x+=12*(1-m); y+=40*(1-m); fade=m;
            } else for(int i=0;i<keys.length;i++) {
                float[] k=keys[i];
                if(i>0&&t>=k[0]-0.14f) {
                    float m=span(t,k[0]-0.14f,k[0]-0.02f);
                    x=keys[i-1][1]+(k[1]-keys[i-1][1])*m;
                    y=keys[i-1][2]+(k[2]-keys[i-1][2])*m;
                }
                if(t>=k[0]-0.03f&&t<k[0]+0.05f) press=1;
                if(t>=k[0]&&t<k[0]+0.16f) ripple=(t-k[0])/0.16f;
            }
            float[] end=keys[keys.length-1];
            if(t>end[0]+0.12f) {
                float m=span(t,end[0]+0.12f,end[0]+0.3f);
                if(m>=1) return;
                x=end[1]+14*m; y=end[2]+40*m; fade=1-m;
            }
            if(ripple>=0) {
                fill.setStyle(Paint.Style.STROKE);
                fill.setStrokeWidth(1.2f*u);
                fill.setColor(alpha(a.BLUE,1-ripple));
                c.drawCircle(X(x),Y(y),(3+9*ripple)*u,fill);
                fill.setStyle(Paint.Style.FILL);
            }
            float r=press>0?4.2f:5f;
            fill.setShadowLayer(2*u,0,1*u,alpha(0x55000000,fade));
            dot(c,x,y,r,alpha(0xddffffff,fade));
            fill.clearShadowLayer();
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeWidth(0.9f*u);
            fill.setColor(alpha(0xff8a94a6,fade));
            c.drawCircle(X(x),Y(y),r*u,fill);
            fill.setStyle(Paint.Style.FILL);
            dot(c,x,y,r*0.42f,alpha(a.BLUE,(press>0?1:.6f)*fade));
        }
        float sheet(Canvas c,float p,float height) {
            if(p<=0) return 200;
            fill.setColor(alpha(0xff000000,.35f*p));
            c.drawRect(X(0),Y(0),X(100),Y(200),fill);
            float top=200-height*p;
            rect(c,0,top,100,height+10,7,a.CARD);
            rect(c,43,top+2.5f,14,1.3f,1,a.LINE);
            return top;
        }

        // ----- общий вид журнала -----
        int[] states=new int[5];
        String[] notes=new String[5];
        void header(Canvas c,String name,String greeting) {
            if(greeting!=null) text(c,greeting,6,10,3.1f,a.MUTED,true);
            text(c,name,6,19,7,a.INK,true);
        }
        void nav(Canvas c,int selected) {
            rect(c,0,188,100,14,6,a.CARD);
            String[] names={"Журнал","Классы","История","Аналитика","Настройки"};
            for(int i=0;i<5;i++) {
                float x=10+i*20;
                boolean on=i==selected;
                if(on) rect(c,x-6,190.5f,12,6,3,a.TINT);
                dot(c,x,193.5f,1.4f,on?a.BLUE:a.MUTED);
                text(c,names[i],x,199.3f,2.2f,on?a.BLUE:a.MUTED,on,Paint.Align.CENTER);
            }
        }
        void journal(Canvas c,int present,int total,String send,boolean sendOn) {
            header(c,"Журнал","Добрый день, Сельби Сапаровна");
            rect(c,67,11.5f,12,10,4,a.CARD);
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeWidth(.8f*u);
            fill.setStrokeCap(Paint.Cap.ROUND);
            fill.setColor(a.BLUE);
            c.drawCircle(X(72.5f),Y(16),2*u,fill);
            c.drawLine(X(74),Y(17.5f),X(75.8f),Y(19.2f),fill);
            fill.setStyle(Paint.Style.FILL);
            rect(c,82,11.5f,12,10,4,a.BLUE);
            center(c,"＋",82,11.5f,12,10,5,Color.WHITE,true);
            fill.setShader(new LinearGradient(X(5),Y(25),X(95),Y(43),0xff3b7fee,0xff2557d6,Shader.TileMode.CLAMP));
            c.drawRoundRect(X(5),Y(25),X(95),Y(43),5*u,5*u,fill);
            fill.setShader(null);
            float f=total==0?0:present/(float)total;
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeWidth(1.4f*u);
            fill.setColor(0x33ffffff);
            c.drawCircle(X(15),Y(34),5.6f*u,fill);
            fill.setColor(f>=.999f?0xff8ff0c6:Color.WHITE);
            c.drawArc(X(9.4f),Y(28.4f),X(20.6f),Y(39.6f),-90,360*f,false,fill);
            fill.setStyle(Paint.Style.FILL);
            center(c,Math.round(f*100)+"%",9,28,12,12,2.9f,Color.WHITE,true);
            text(c,"7А · "+present+" из "+total,24,33.4f,4.8f,Color.WHITE,true);
            text(c,"1-я смена · урок 2",24,38.4f,2.8f,0xf2ffffff,false);
            rect(c,73,29,19,10,5,0x33ffffff);
            center(c,"Урок 2 ▾",73,29,19,10,2.9f,Color.WHITE,true);
            String[] tabs={"7А","8Б","9В"};
            int[] sizes={26,24,25};
            for(int i=0;i<3;i++) {
                float x=5+i*21;
                rect(c,x,46,19,8,4,i==0?a.INK:a.CARD);
                center(c,tabs[i]+"  "+sizes[i],x,46,19,8,3f,i==0?(a.dark?a.PAPER:Color.WHITE):a.INK,true);
            }
            rect(c,5,57,35,9,4,a.BLUE);
            center(c,"Перекличка",5,57,35,9,3,Color.WHITE,true);
            rect(c,42,57,30,9,4,a.MINT);
            center(c,"Все здесь",42,57,30,9,3,a.GREEN,true);
            rect(c,74,57,21,9,4,a.CARD);
            center(c,"Нет · "+(total-present),74,57,21,9,3,a.INK,true);
            rect(c,5,69,90,5*15,6,a.CARD);
            for(int i=0;i<5;i++) row(c,i,69+i*15);
            if(sendOn) {
                rect(c,5,176,90,9,4.5f,a.BLUE);
                center(c,send,5,176,90,9,3.2f,Color.WHITE,true);
            }
            nav(c,0);
        }
        void row(Canvas c,int i,float y) {
            if(i>0) rect(c,18,y,74,0.3f,0,a.LINE);
            int s=states[i];
            if(s==1||s==2) {
                fill.setShader(new LinearGradient(X(5),0,X(60),0,s==1?(a.dark?0x30ff9e9e:0x18c2362c):(a.dark?0x30ffcf7a:0x18c98a00),Color.TRANSPARENT,Shader.TileMode.CLAMP));
                c.drawRoundRect(X(6),Y(y+0.5f),X(94),Y(y+14.5f),4*u,4*u,fill);
                fill.setShader(null);
            }
            int[] bg={0xffe3ecff,0xffe6f6ee,0xfffff0db,0xfff1e8ff,0xffffe6ee};
            int[] fg={0xff2457c5,0xff0e7a52,0xff9a5a00,0xff6b3fc4,0xffb4285c};
            dot(c,12,y+7.5f,4.3f,a.dark?a.TILE:bg[i]);
            center(c,NAMES[i].substring(0,1),7.7f,y+3.2f,8.6f,8.6f,3.4f,a.dark?a.BLUE:fg[i],true);
            String[] parts=NAMES[i].split(" ");
            String note=notes[i]!=null?notes[i]:s==0?"":"SMS ещё не отправлено";
            text(c,parts[0]+" "+parts[1],19,note.isEmpty()?y+8.6f:y+6.4f,3.1f,a.INK,true);
            text(c,note,19,y+10.9f,2.4f,note.startsWith("✓")?a.GREEN:a.MUTED,false);
            String[] labels={"Здесь","Нет в школе","Нет на уроке","Опоздал"};
            int[] back={a.MINT,a.ROSE,a.HONEY,a.TINT};
            int[] front={a.GREEN,a.RED,a.AMBER,a.BLUE};
            rect(c,61,y+3.5f,25,8,4,back[s]);
            center(c,labels[s],61,y+3.5f,25,8,2.6f,front[s],true);
            for(int d=-1;d<=1;d++) dot(c,90.5f,y+7.5f+d*1.6f,0.55f,a.MUTED);
        }
        int present(){int n=26;for(int s:states)if(s==1||s==2)n--;return n;}
        void clear(){java.util.Arrays.fill(states,0);java.util.Arrays.fill(notes,null);}

        // ----- сцены -----
        void intro(Canvas c,float t) {
            float s=0.7f+0.3f*span(t,0,.25f);
            float cx=50, cy=78;
            fill.setShader(new LinearGradient(X(cx-16*s),Y(cy-16*s),X(cx+16*s),Y(cy+16*s),0xff3f86f5,0xff2557d6,Shader.TileMode.CLAMP));
            c.drawRoundRect(X(cx-16*s),Y(cy-16*s),X(cx+16*s),Y(cy+16*s),9*u*s,9*u*s,fill);
            fill.setShader(null);
            // раскрытая книга
            float k=s;
            rect(c,cx-10*k,cy-7*k,9.4f*k,14*k,1.5f*k,Color.WHITE);
            rect(c,cx+0.6f*k,cy-7*k,9.4f*k,14*k,1.5f*k,Color.WHITE);
            for(int i=0;i<3;i++){rect(c,cx-8*k,cy-3.5f*k+i*3.5f*k,6*k,0.9f*k,0.4f,0xff9db8ee);rect(c,cx+2.6f*k,cy-3.5f*k+i*3.5f*k,6*k,0.9f*k,0.4f,0xff9db8ee);}
            float f=span(t,.2f,.45f);
            text(c,"Учитель онлайн",50,112+(1-f)*6,7.4f,alpha(a.INK,f),true,Paint.Align.CENTER);
            float g=span(t,.35f,.6f);
            text(c,"Журнал посещаемости",50,121+(1-g)*6,3.6f,alpha(a.MUTED,g),false,Paint.Align.CENTER);
            text(c,"и SMS родителям",50,126.5f+(1-g)*6,3.6f,alpha(a.MUTED,g),false,Paint.Align.CENTER);
            float h=span(t,.55f,.8f);
            rect(c,22,140,56,10,5,alpha(a.TINT,h));
            center(c,"▶  1 минута",22,140,56,10,3.4f,alpha(a.BLUE,h),true);
            text(c,"Создано Самуэлем",50,188,2.8f,alpha(a.MUTED,h),true,Paint.Align.CENTER);
        }
        void pupils(Canvas c,float t) {
            header(c,"Классы",null);
            rect(c,70,12.5f,25,8,4,a.BLUE);
            center(c,"＋ Ученик",70,12.5f,25,8,2.9f,Color.WHITE,true);
            rect(c,5,26,19,8,4,a.INK);
            center(c,"7А  "+(t>.86f?4:3),5,26,19,8,3f,a.dark?a.PAPER:Color.WHITE,true);
            boolean added=t>.86f;
            String[] names={"Аманов Батыр","Бердыев Мерген","Гельдыева Айна"};
            int rows=added?4:3;
            rect(c,5,38,90,rows*15,6,a.CARD);
            java.util.List<String> list=new java.util.ArrayList<>(java.util.Arrays.asList(names));
            if(added) list.add(1,"Атаева Огулджан");
            for(int i=0;i<rows;i++) {
                float y=38+i*15;
                if(i>0) rect(c,18,y,74,0.3f,0,a.LINE);
                boolean fresh=added&&i==1;
                if(fresh) rect(c,6,y+0.5f,88,14,4,alpha(a.TINT,1-span(t,.9f,1)));
                dot(c,12,y+7.5f,4.3f,a.TILE);
                center(c,list.get(i).substring(0,1),7.7f,y+3.2f,8.6f,8.6f,3.4f,a.BLUE,true);
                text(c,list.get(i),19,y+6.4f,3.1f,a.INK,true);
                text(c,"+993 6"+(i+1)+" 23 45 6"+i,19,y+10.9f,2.4f,a.MUTED,false);
                rect(c,74,y+4,18,7,3.5f,a.TINT);
                center(c,"Править",74,y+4,18,7,2.5f,a.BLUE,true);
            }
            nav(c,1);
            float p=span(t,.18f,.28f)*(1-span(t,.8f,.88f));
            float top=sheet(c,p,118);
            if(p>0) {
                text(c,"Новый ученик",8,top+13,4.4f,a.INK,true);
                text(c,"Ученик",7,top+21,2.5f,a.MUTED,true);
                field(c,6,top+23,88,"Атаева Огулджан",t,.3f,.5f,"Фамилия и имя");
                text(c,"Класс",7,top+39,2.5f,a.MUTED,true);
                text(c,"Буква",53,top+39,2.5f,a.MUTED,true);
                field(c,6,top+41,42,"7",t,.52f,.55f,"1–12");
                field(c,52,top+41,42,"А",t,.57f,.6f,"Б");
                text(c,"Телефон родителя",7,top+57,2.5f,a.MUTED,true);
                field(c,6,top+59,64,"+993 61 23 45 67",t,.62f,.74f,"+993 …");
                rect(c,72,top+59,22,9,4,a.TINT);
                center(c,"Контакты",72,top+59,22,9,2.6f,a.BLUE,true);
                rect(c,6,top+100,24,10,5,a.TILE);
                center(c,"Отмена",6,top+100,24,10,3f,a.INK,true);
                rect(c,32,top+100,22,10,5,a.TINT);
                center(c,"Ещё",32,top+100,22,10,3f,a.BLUE,true);
                rect(c,56,top+100,38,10,5,a.BLUE);
                center(c,"Сохранить",56,top+100,38,10,3f,Color.WHITE,true);
            }
            finger(c,t,new float[][]{{.15f,82,16.5f},{.29f,50,top(.29f,118)+27.5f},{.77f,75,top(.77f,118)+105}});
        }
        float top(float at,float h){return 200-h;}
        void field(Canvas c,float x,float y,float w,String value,float t,float from,float to,String hint) {
            boolean focus=t>=from&&t<to+0.04f;
            rect(c,x,y,w,9,4,focus?a.BLUE:a.LINE);
            rect(c,x+(focus?0.5f:0.3f),y+(focus?0.5f:0.3f),w-(focus?1:0.6f),9-(focus?1:0.6f),3.6f,focus?a.TINT:a.TILE);
            String s=typed(value,t,from,to);
            if(s.isEmpty()) text(c,hint,x+3,y+6,3f,a.MUTED,false);
            else text(c,s,x+3,y+6,3f,a.INK,false);
            if(focus&&((int)(time/450))%2==0) {
                ink.setTextSize(3f*u);
                float cx=x+3+ink.measureText(s)/u+0.4f;
                rect(c,cx,y+2,0.4f,5,0,a.BLUE);
            }
        }
        void timetable(Canvas c,float t) {
            header(c,"Настройки",null);
            text(c,"РАБОТА",7,30,2.4f,a.MUTED,true);
            rect(c,5,33,90,32,6,a.CARD);
            settingRow(c,36,"Расписание классов","Какой класс на каком уроке");
            rect(c,22,49,70,0.3f,0,a.LINE);
            settingRow(c,51,"SMS · шаблоны и SIM","Русский · SIM по умолчанию");
            text(c,"ОФОРМЛЕНИЕ",7,74,2.4f,a.MUTED,true);
            rect(c,5,77,90,32,6,a.CARD);
            settingRow(c,80,"Имя для приветствия","Сельби Сапаровна");
            rect(c,22,93,70,0.3f,0,a.LINE);
            settingRow(c,95,"Видеоинструкция","Как пользоваться за 1 минуту");
            nav(c,4);
            float p=span(t,.14f,.24f)*(1-span(t,.86f,.94f));
            float top=sheet(c,p,150);
            if(p>0) {
                text(c,"Расписание классов",8,top+13,4.2f,a.INK,true);
                rect(c,6,top+18,88,9,4.5f,a.TILE);
                String[] d={"Пн","Вт","Ср","Чт","Пт","Сб"};
                for(int i=0;i<6;i++){float x=6.5f+i*14.5f;if(i==0)rect(c,x,top+18.5f,14,8,4,a.BLUE);center(c,d[i],x,top+18.5f,14,8,2.8f,i==0?Color.WHITE:a.INK,true);}
                rect(c,6,top+30,88,9,4.5f,a.TILE);
                rect(c,6.5f,top+30.5f,43.5f,8,4,a.CARD);
                center(c,"1-я смена",6.5f,top+30.5f,43.5f,8,2.8f,a.BLUE,true);
                center(c,"2-я смена",50,top+30.5f,43.5f,8,2.8f,a.MUTED,true);
                String[] times={"08:30–09:15","09:20–10:05","10:10–10:55","11:00–11:45","11:50–12:35","12:40–13:25"};
                String[] plan={"","7А","8Б","","9В",""};
                float[] when={0,.4f,.6f,0,.76f,0};
                for(int i=0;i<6;i++) {
                    float y=top+44+i*15;
                    dot(c,10,y+4.5f,3.3f,a.TINT);
                    center(c,""+(i+1),6.7f,y+1.2f,6.6f,6.6f,2.8f,a.BLUE,true);
                    text(c,times[i],17,y+5.6f,3f,a.INK,true);
                    boolean set=!plan[i].isEmpty()&&t>=when[i];
                    float flash=set?1-span(t,when[i],when[i]+.08f):0;
                    rect(c,62,y,32,9,4.5f,set?a.TINT:a.TILE);
                    if(flash>0) rect(c,62,y,32,9,4.5f,alpha(a.BLUE,.35f*flash));
                    center(c,(set?plan[i]:"Нет занятия")+"  ▾",62,y,32,9,2.7f,set?a.BLUE:a.MUTED,true);
                }
            }
            float tp=200-150;
            finger(c,t,new float[][]{{.11f,40,41},{.4f,78,tp+44+15+4.5f},{.6f,78,tp+44+30+4.5f},{.76f,78,tp+44+60+4.5f}});
        }
        void settingRow(Canvas c,float y,String head,String sub) {
            rect(c,8,y+1,10,10,3.5f,a.TINT);
            dot(c,13,y+6,1.6f,a.BLUE);
            text(c,head,22,y+5.2f,3.1f,a.INK,true);
            text(c,sub,22,y+9.6f,2.4f,a.MUTED,false);
            text(c,"›",91,y+7.4f,4f,a.MUTED,false,Paint.Align.RIGHT);
        }
        void marks(Canvas c,float t) {
            clear();
            if(t>=.3f) states[1]=1;
            if(t>=.55f) states[3]=1;
            if(t>=.8f) states[3]=0;
            journal(c,present(),26,present()<26?"Проверить SMS  ·  "+(26-present()):"Отметьте отсутствующих",present()<26);
            label(c,t,.3f,.5f,"1 нажатие → «Нет в школе»",120);
            label(c,t,.8f,1f,"Ещё раз → снова «Здесь»",150);
            finger(c,t,new float[][]{{.3f,73,69+15+7.5f},{.55f,73,69+45+7.5f},{.8f,73,69+45+7.5f}});
        }
        void label(Canvas c,float t,float from,float to,String s,float y) {
            float f=span(t,from,from+.06f)*(1-span(t,to-.04f,to));
            if(f<=0) return;
            ink.setTextSize(3f*u);
            float w=ink.measureText(s)/u+10;
            rect(c,50-w/2,y,w,9,4.5f,alpha(a.dark?0xffe8ecf4:0xff1e2430,f));
            center(c,s,50-w/2,y,w,9,3f,alpha(a.dark?0xff141821:Color.WHITE,f),true);
        }
        void rollCall(Canvas c,float t) {
            if(t<.18f) {
                clear();
                journal(c,26,26,"",false);
                finger(c,t,new float[][]{{.16f,22,61.5f}});
                return;
            }
            int i=t<.4f?0:t<.62f?1:t<.84f?2:3;
            text(c,"7А · урок 2",7,14,4,a.INK,true);
            text(c,(i+1)+" из 26",93,14,3.6f,a.MUTED,true,Paint.Align.RIGHT);
            rect(c,7,19,86,1.8f,.9f,a.LINE);
            rect(c,7,19,3.5f+i*7,1.8f,.9f,a.BLUE);
            float in=span(t,i==0?.18f:i==1?.4f:i==2?.62f:.84f,i==0?.23f:i==1?.45f:i==2?.67f:.89f);
            dot(c,50,46,13*(.85f+.15f*in),a.dark?a.TILE:0xffe3ecff);
            center(c,NAMES[i].substring(0,1),37,33,26,26,12,a.dark?a.BLUE:0xff2457c5,true);
            text(c,NAMES[i],50,74,7.4f,alpha(a.INK,in),true,Paint.Align.CENTER);
            boolean no=t>=.58f&&t<.62f, yes=(t>=.36f&&t<.4f)||(t>=.8f&&t<.84f);
            rect(c,7,86,41,28,6,no?a.RED:a.ROSE);
            center(c,"Нет",7,86,41,28,7,no?a.CARD:a.RED,true);
            rect(c,52,86,41,28,6,yes?a.GREEN:a.MINT);
            center(c,"Здесь",52,86,41,28,7,yes?a.CARD:a.GREEN,true);
            String[] extra={"‹ Назад","Опоздал","Дальше ›"};
            for(int k=0;k<3;k++) {
                rect(c,7+k*29,119,28,11,4,a.CARD);
                center(c,extra[k],7+k*29,119,28,11,3.4f,k==1?a.INK:a.BLUE,true);
            }
            finger(c,t,new float[][]{{.36f,72,102},{.58f,28,102},{.8f,72,102}});
        }
        void more(Canvas c,float t) {
            clear();
            states[1]=1;
            if(t>=.66f) states[2]=2;
            journal(c,present(),26,"Проверить SMS  ·  "+(26-present()),true);
            float p=span(t,.24f,.33f)*(1-span(t,.68f,.76f));
            float top=sheet(c,p,96);
            if(p>0) {
                text(c,"Бердыев Мерген · 7А",8,top+13,4f,a.INK,true);
                String[] o={"Здесь","Нет в школе • вся смена","Нет на уроке № 2","Опоздал на этот урок","Пришёл с урока…"};
                int[] col={0xff17af77,0xffef5350,0xffeea12b,0xff3979ed,0xff8e82e0};
                for(int i=0;i<5;i++) {
                    float y=top+19+i*13;
                    boolean hit=i==2&&t>=.6f;
                    rect(c,6,y,88,11,4,hit||i==0?a.TINT:a.TILE);
                    dot(c,11,y+5.5f,1.3f,col[i]);
                    text(c,o[i],15,y+7,3f,i==0||hit?a.BLUE:a.INK,true);
                    if(i==0) text(c,"✓",91,y+7.2f,3.2f,a.BLUE,true,Paint.Align.RIGHT);
                }
            }
            float tp=200-96;
            finger(c,t,new float[][]{{.2f,90.5f,69+30+7.5f},{.6f,50,tp+19+26+5.5f}});
        }
        void undo(Canvas c,float t) {
            clear();
            states[1]=1;states[2]=2;
            if(t>=.2f&&t<.6f) states[0]=1;
            journal(c,present(),26,"Проверить SMS  ·  "+(26-present()),true);
            float s=span(t,.22f,.3f)*(1-span(t,.6f,.66f));
            if(s>0) {
                float y=164+(1-s)*6;
                rect(c,5,y,90,10,4,alpha(a.dark?0xffe8ecf4:0xff1e2430,s));
                text(c,"Аманов Б. — нет в школе",9,y+6.3f,2.8f,alpha(a.dark?0xff141821:Color.WHITE,s),false);
                text(c,"Отменить",91,y+6.3f,2.9f,alpha(a.dark?0xff2457c5:0xff8fb8ff,s),true,Paint.Align.RIGHT);
            }
            float s2=span(t,.64f,.7f)*(1-span(t,.92f,.98f));
            if(s2>0) {
                rect(c,5,164,90,10,4,alpha(a.dark?0xffe8ecf4:0xff1e2430,s2));
                text(c,"Отметки восстановлены",9,170.3f,2.8f,alpha(a.dark?0xff141821:Color.WHITE,s2),false);
            }
            finger(c,t,new float[][]{{.2f,73,69+7.5f},{.58f,84,169}});
        }
        void sms(Canvas c,float t) {
            clear();
            states[1]=1;states[2]=2;
            boolean sent=t>=.74f;
            if(sent){notes[1]="✓ SMS отправлено";notes[2]="✓ SMS отправлено";}
            journal(c,present(),26,sent?"Новых SMS нет":"Проверить SMS  ·  2",!sent);
            float p=span(t,.22f,.31f)*(1-span(t,.74f,.82f));
            float top=sheet(c,p,150);
            if(p>0) {
                text(c,"Сообщения родителям",8,top+13,4.2f,a.INK,true);
                rect(c,6,top+18,88,9,4.5f,a.TILE);
                center(c,"SIM по умолчанию  ▾",6,top+18,88,9,2.8f,a.BLUE,true);
                String[][] m={{"+993 61 23 45 67","Атаева Огулджан (7А) —","нет в школе."},{"+993 65 11 22 33","Бердыев Мерген (7А) —","нет на уроке № 2."}};
                for(int i=0;i<2;i++) {
                    float y=top+31+i*36;
                    rect(c,6,y,88,33,5,a.TILE);
                    rect(c,9,y+3,5,5,1.2f,a.BLUE);
                    text(c,"✓",11.5f,y+7,3.2f,Color.WHITE,true,Paint.Align.CENTER);
                    text(c,m[i][0],17,y+7,3f,a.INK,true);
                    rect(c,9,y+11,82,19,4,a.CARD);
                    text(c,"21.12.2026 • 1-я смена •",12,y+17,2.7f,a.INK,false);
                    text(c,m[i][1],12,y+21.6f,2.7f,a.INK,false);
                    text(c,m[i][2],12,y+26.2f,2.7f,a.INK,false);
                }
                rect(c,6,top+108,88,10,4,a.ROSE);
                text(c,"Проверьте номера и имена.",9,top+114.3f,2.7f,a.RED,true);
                rect(c,6,top+132,32,10,5,a.TILE);
                center(c,"Отмена",6,top+132,32,10,3f,a.INK,true);
                rect(c,40,top+132,54,10,5,a.BLUE);
                center(c,"Отправить (2)",40,top+132,54,10,3f,Color.WHITE,true);
            }
            label(c,t,.82f,1f,"Статус SMS виден у ученика",150);
            finger(c,t,new float[][]{{.2f,50,180.5f},{.7f,67,50+137}});
        }
        void history(Canvas c,float t) {
            boolean stats=t>=.5f;
            if(!stats) {
                header(c,"История",null);
                rect(c,70,12.5f,25,8,4,a.CARD);
                center(c,"16 дек",70,12.5f,25,8,2.8f,a.BLUE,true);
                String[] d={"Пон","Вто","Сре","Чет","Пят","Суб"};
                for(int i=0;i<6;i++) {
                    float x=5+i*15.2f;
                    boolean on=i==2;
                    rect(c,x,25,13.6f,17,4,on?a.BLUE:a.CARD);
                    text(c,d[i],x+6.8f,30.5f,2.4f,on?0xe6ffffff:a.MUTED,true,Paint.Align.CENTER);
                    text(c,""+(14+i),x+6.8f,37.5f,4.2f,on?Color.WHITE:a.INK,true,Paint.Align.CENTER);
                }
                rect(c,5,46,90,8,4,a.CARD);
                center(c,"Все классы · открыть по урокам  ›",5,46,90,8,2.7f,a.BLUE,true);
                text(c,"Отсутствовали · 3",6,64,4,a.INK,true);
                text(c,"7А КЛАСС",7,72,2.4f,a.MUTED,true);
                rect(c,5,75,90,30,6,a.CARD);
                histRow(c,75,1,"1-я смена · нет в школе",a.RED);
                rect(c,18,90,74,0.3f,0,a.LINE);
                histRow(c,90,2,"1-я смена · урок 2",a.AMBER);
                text(c,"8Б КЛАСС",7,114,2.4f,a.MUTED,true);
                rect(c,5,117,90,15,6,a.CARD);
                histRow(c,117,4,"1-я смена · уроки 3, 4",a.AMBER);
                nav(c,2);
            } else {
                header(c,"Аналитика",null);
                rect(c,5,25,90,11,5,a.CARD);
                center(c,"Декабрь 2026",5,25,90,11,3.6f,a.INK,true);
                text(c,"‹",10,32.5f,4.4f,a.BLUE,true);
                text(c,"›",88,32.5f,4.4f,a.MUTED,true);
                String[] chips={"Все классы","7А","8Б","9В"};
                float x=5;
                for(int i=0;i<4;i++){ink.setTextSize(2.8f*u);float w=ink.measureText(chips[i])/u+7;rect(c,x,39,w,8,4,i==0?a.INK:a.CARD);center(c,chips[i],x,39,w,8,2.8f,i==0?(a.dark?a.PAPER:Color.WHITE):a.INK,true);x+=w+2;}
                int[] vals={14,5,21,6};
                String[] cap={"дней","целых","уроков","опозд."};
                int[] bg={a.TINT,a.ROSE,a.HONEY,a.TILE}, fg={a.BLUE,a.RED,a.AMBER,a.MUTED};
                for(int i=0;i<4;i++){float tx=5+i*23;rect(c,tx,50,21,15,4,bg[i]);center(c,""+Math.round(vals[i]*span(t,.5f,.7f)),tx,51,21,8,4.6f,fg[i],true);center(c,cap[i],tx,58,21,6,2.3f,a.MUTED,false);}
                text(c,"ЧАЩЕ ВСЕХ ПРОПУСКАЮТ",7,74,2.4f,a.MUTED,true);
                rect(c,5,77,90,64,6,a.CARD);
                int[] miss={6,4,3,1};
                int[] who={1,4,2,0};
                for(int i=0;i<4;i++) {
                    float y=77+i*16;
                    if(i>0) rect(c,18,y,74,0.3f,0,a.LINE);
                    dot(c,12,y+8,4.3f,a.TILE);
                    center(c,NAMES[who[i]].substring(0,1),7.7f,y+3.7f,8.6f,8.6f,3.4f,a.BLUE,true);
                    text(c,NAMES[who[i]],19,y+6,3f,a.INK,true);
                    text(c,miss[i]+" дн. с пропусками",19,y+10,2.3f,a.MUTED,false);
                    rect(c,19,y+12,70,1.6f,0.8f,a.TILE);
                    float g=span(t,.55f+i*.05f,.8f+i*.05f);
                    rect(c,19,y+12,70*miss[i]/6f*g,1.6f,0.8f,i==0?a.RED:a.AMBER);
                }
                nav(c,3);
            }
            finger(c,t,new float[][]{{.47f,70,194}});
        }
        void histRow(Canvas c,float y,int who,String note,int color) {
            dot(c,12,y+7.5f,4.3f,a.TILE);
            center(c,NAMES[who].substring(0,1),7.7f,y+3.2f,8.6f,8.6f,3.4f,a.BLUE,true);
            text(c,NAMES[who],19,y+6.4f,3.1f,a.INK,true);
            text(c,note,19,y+10.9f,2.4f,color,false);
        }
        void finish(Canvas c,float t) {
            float s=span(t,0,.2f);
            dot(c,50,80,20*s,a.MINT);
            fill.setStyle(Paint.Style.STROKE);
            fill.setStrokeWidth(3*u);
            fill.setStrokeCap(Paint.Cap.ROUND);
            fill.setStrokeJoin(Paint.Join.ROUND);
            fill.setColor(a.GREEN);
            float d=span(t,.15f,.4f);
            Path tick=new Path();
            tick.moveTo(X(40),Y(80));
            float mid=Math.min(1,d*2), end=Math.max(0,d*2-1);
            tick.lineTo(X(40+7*mid),Y(80+7*mid));
            if(end>0) tick.lineTo(X(47+14*end),Y(87-15*end));
            c.drawPath(tick,fill);
            fill.setStyle(Paint.Style.FILL);
            float f=span(t,.3f,.5f);
            text(c,"Всё готово!",50,118+(1-f)*5,6.6f,alpha(a.INK,f),true,Paint.Align.CENTER);
            text(c,"Пересмотреть ролик:",50,128,3.4f,alpha(a.MUTED,f),false,Paint.Align.CENTER);
            text(c,"Настройки → Видеоинструкция",50,133.5f,3.4f,alpha(a.BLUE,f),true,Paint.Align.CENTER);
            text(c,"Создано Самуэлем",50,188,2.8f,alpha(a.MUTED,f),true,Paint.Align.CENTER);
        }
    }
}
