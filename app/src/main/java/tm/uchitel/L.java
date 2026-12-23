package tm.uchitel;

import java.util.*;
import java.util.function.Function;
import java.util.regex.*;

/**
 * Язык интерфейса. В коде надписи написаны по-русски, перед показом они проходят через t().
 * Имена учеников и тексты SMS под эти правила не подходят и остаются как есть.
 */
final class L {
    static volatile boolean tm;
    private static final Map<String,String> WORDS=new HashMap<>();
    private static final List<Pattern> RULES=new ArrayList<>();
    private static final List<Function<Matcher,String>> ANSWERS=new ArrayList<>();
    private static final Pattern AFFIX=Pattern.compile("([‹＋✓⚠…↶⋯▶]\\s*)?(.*?)(\\s*[›▾])?",Pattern.DOTALL);
    static final String[] MONTHS={"ýanwar","fewral","mart","aprel","maý","iýun","iýul","awgust","sentýabr","oktýabr","noýabr","dekabr"};
    private static final String[] RU={"янв","фев","мар","апр","ма","июн","июл","авг","сен","окт","ноя","дек"};

    static void load(android.content.SharedPreferences db) {
        tm=db.getString("ui",Locale.getDefault().getLanguage().equals("tk")?"tk":"ru").equals("tk");
    }
    static String t(String s) {
        if(!tm||s==null||s.isEmpty()) return s;
        String exact=WORDS.get(s);
        if(exact!=null) return exact;
        for(int i=0;i<RULES.size();i++) {
            Matcher m=RULES.get(i).matcher(s);
            if(m.matches()) {
                String r=ANSWERS.get(i).apply(m);
                if(r!=null) return r;
            }
        }
        for(String glue:new String[]{"\n","  ·  "," · "}) if(s.contains(glue)) {
            String[] parts=s.split(Pattern.quote(glue),-1);
            for(int i=0;i<parts.length;i++) parts[i]=t(parts[i]);
            return String.join(glue,parts);
        }
        Matcher m=AFFIX.matcher(s);
        if(m.matches()&&(m.group(1)!=null||m.group(3)!=null)&&!m.group(2).isEmpty())
            return (m.group(1)==null?"":m.group(1))+t(m.group(2))+(m.group(3)==null?"":m.group(3));
        return s;
    }
    /** Порядковое окончание: 1-nji, 6-njy, 9-njy, 10-njy. */
    static String nth(String number) {
        int n=Integer.parseInt(number), last=n%10, ten=n/10%10;
        boolean back=last==6||last==9||last==0&&(ten==1||ten==3||ten==4||ten==6||ten==9);
        return n+(back?"-njy":"-nji");
    }
    private static String month(String ru) {
        String low=ru.toLowerCase(Locale.ROOT);
        for(int i=0;i<12;i++) if(low.startsWith(RU[i])&&(i!=4||low.length()<=3)) return MONTHS[i];
        return null;
    }
    private static void w(String... pairs) { for(int i=0;i<pairs.length;i+=2) WORDS.put(pairs[i],pairs[i+1]); }
    private static void r(String pattern,Function<Matcher,String> answer) { RULES.add(Pattern.compile(pattern,Pattern.DOTALL)); ANSWERS.add(answer); }

    static {
        w("Журнал","Žurnal","Классы","Synplar","История","Taryh","Аналитика","Seljerme","Настройки","Sazlamalar",
          "Доброе утро","Ertiriňiz haýyrly","Добрый день","Gündiziňiz haýyrly","Добрый вечер","Agşamyňyz haýyrly","Доброй ночи","Gijäňiz rahat",
          "Здравствуйте,","Salam,","Здравствуйте!","Salam!","Учитель онлайн","Mugallym onlaýn","Создано Самуэлем","Samuel tarapyndan döredildi",
          "Ученик","Okuwçy","Дата","Sene","Выбрать дату","Senäni saýla","Поиск","Gözleg","Сортировка","Tertipleme",
          "Перекличка","Ýoklama","Все здесь","Hemmesi bar","Нет","Ýok","Здесь","Bar","Нет в школе","Mekdepde ýok","Нет на уроке","Sapakda ýok",
          "Опоздал","Gijä galdy","Выходной","Dynç güni","Понятно","Düşnükli","Отмена","Ýatyr","Отменить","Yza al","Закрыть","Ýap","Готово","Taýýar",
          "Сохранить","Ýatda sakla","Применить","Ulan","Сегодня","Şu gün","Удалить","Poz","Изменить","Üýtget","Ещё","Ýene","Исправить","Düzet",
          "Пропустить","Geç","Далее","Dowam","Начать","Başla","Начать работу","Işe başla","Продолжить","Dowam et","Пауза","Sakla","Предыдущий шаг","Öňki ädim",
          "Закрыть окно","Penjiräni ýap","Найти ученика","Okuwçyny gözle","Закрыть поиск","Gözlegi ýap","Добавить ученика","Okuwçy goş",
          "Отменить последнюю отметку","Soňky belligi yza al","Отметить: все присутствуют","Belle: hemmesi bar",
          "Показать всех","Hemmesini görkez","Показать только отсутствующих","Diňe gelmedikleri görkez","Выберите вариант","Saýlaň");
        w("Как вас зовут?","Adyňyz näme?","Имя появится в приветствии на главном экране.","Adyňyz baş sahypadaky salamda görkeziler.",
          "Имя и отчество","Adyňyz we ataňyzyň ady","Язык приложения","Programmanyň dili","Введите имя","Adyňyzy ýazyň",
          "Не удалось прочитать журнал","Žurnaly okap bolmady","Сегодня выходной","Şu gün dynç güni","отдыхайте","dynç alyň","выбрано вручную","el bilen saýlandy",
          "Урок сменился. Проверьте отметки ещё раз.","Sapak çalyşdy. Bellikleri täzeden barlaň.","Проверьте выбранный урок","Saýlanan sapagy barlaň",
          "Урок сменился. Проверьте список.","Sapak çalyşdy. Sanawy barlaň.",
          "Как отмечать","Nädip bellemeli",
          "Нажмите на статус ученика — «Нет в школе», ещё раз — «Здесь». «⋯» — другие отметки. «Перекличка» покажет учеников по одному.",
          "Okuwçynyň belligine basyň — «Mekdepde ýok», ýene basyň — «Bar». «⋯» — beýleki bellikler. «Ýoklama» okuwçylary ýeke-ýekeden görkezer.",
          "Нет классов","Synp ýok","Все на месте","Hemmesi bar","Никого не нашли","Hiç kim tapylmady","В этом классе сегодня нет отсутствующих.","Bu synpda şu gün gelmedik ýok.",
          "Начните со списка класса","Synpyň sanawyndan başlaň","Впишите имя, класс и телефон родителя. Кнопка «Ещё» сразу откроет следующего ученика.",
          "Adyny, synpyny we ene-atasynyň telefonyny ýazyň. «Ýene» düwmesi indiki okuwçyny açar.","Добавить учеников","Okuwçylary goş",
          "Вернуться к сегодняшнему дню","Şu güne dolan","Проверить SMS","SMS barla","SMS ещё не отправлено","SMS entek ugradylmady","Телефон не указан","Telefon ýazylmady",
          "Добавить телефон","Telefon goş","Позвонить родителям","Ene-atasyna jaň et");
        w("Все классы","Ähli synplar","открыть по урокам","sapaklar boýunça aç","Все отсутствующие за день","Günüň ähli gelmedikleri","Отсутствовали","Gelmedikler","Найдено","Tapyldy",
          "Все были на месте","Hemmesi gelipdir","За этот день нет отметок об отсутствии.","Bu gün üçin gelmedik bellik ýok.","Проверьте написание имени.","Adyň ýazylyşyny barlaň.",
          "Пон","Duş","Вто","Siş","Сре","Çar","Чет","Pen","Пят","Ann","Суб","Şen","Пн","Du","Вт","Si","Ср","Ça","Чт","Pe","Пт","An","Сб","Şe",
          "Понедельник","Duşenbe","Вторник","Sişenbe","Среда","Çarşenbe","Четверг","Penşenbe","Пятница","Anna","Суббота","Şenbe",
          "понедельник","duşenbe","вторник","sişenbe","среда","çarşenbe","четверг","penşenbe","пятница","anna","суббота","şenbe","воскресенье","ýekşenbe",
          "Выберите дату","Senäni saýlaň","Порядок классов","Synplaryň tertibi","Фамилии внутри класса","Synpdaky familiýalar",
          "Сначала старшие","Ilki ýokary synplar","Сначала младшие","Ilki aşaky synplar","От Я до А","Z-den A-a çenli","От А до Я","A-dan Z-e çenli",
          "Авто — по времени звонков","Awto — jaň wagty boýunça","Смена и урок","Çalşyk we sapak","Нет занятия","Sapak ýok","Расписание классов","Synplaryň sapak tertibi",
          "Классы берутся из списка учеников. Выбор сохраняется сразу. В режиме «Авто» журнал сам откроет нужный класс, когда начнётся урок.",
          "Synplar okuwçylaryň sanawyndan alynýar. Saýlaw derrew ýatda saklanýar. «Awto» düzgüninde sapak başlanda žurnal gerekli synpy özi açar.",
          "нет в школе","mekdepde ýok");
        w("Работа","Iş","Какой класс на каком уроке — журнал откроет его сам","Haýsy synp haýsy sapakda — žurnal özi açar","SMS · шаблоны и SIM","SMS · nusgalar we SIM",
          "Имена родителей из контактов","Kontaktlardan ene-ata atlary","Выключены","Öçük","нажмите, чтобы включить","açmak üçin basyň","Включены","Açyk",
          "Оформление","Görnüş","Имя для приветствия","Salam üçin at","Не указано","Ýazylmady","Тёмная тема","Garaňky görnüş","Включена","Açyk","бережёт глаза вечером","agşam gözi goraýar",
          "Выключена","Öçük","Крупный текст","Uly ýazgy","Включён","Açyk","Выключен","Öçük","Помощь","Kömek","Видеоинструкция","Wideo görkezme",
          "Как пользоваться приложением — за 1 минуту","Programmany ulanmak — 1 minutda","Как отмечать учеников","Okuwçylary nädip bellemeli","Короткая памятка по перекличке и SMS","Ýoklama we SMS barada gysga ýatlatma",
          "Резервная копия","Ätiýaçlyk nusga","Сохранить копию журнала","Žurnalyň nusgasyny sakla","Ученики, отметки, расписание и шаблоны в одном файле","Okuwçylar, bellikler, tertip we nusgalar bir faýlda",
          "Восстановить из копии","Nusgadan dikelt","Перенос на новый телефон или после переустановки","Täze telefona geçirmek ýa-da täzeden gurnandan soň","Приложение","Programma",
          "Например, Сельби Сапаровна","Mysal üçin, Selbi Saparowna","Показывается в приветствии на главном экране. Оставьте пустым, чтобы не показывать.","Baş sahypadaky salamda görkezilýär. Görkezmezlik üçin boş goýuň.",
          "Как к вам обращаться?","Size nähili ýüzlenmeli?","Русский + Türkmençe","Rusça + Türkmençe","Оба языка","Iki dil",
          "Нажмите на статус — ученик станет «Нет в школе» на всю смену.","Bellige basyň — okuwçy tutuş çalşyk üçin «Mekdepde ýok» bolar.",
          "Нажмите ещё раз — отметка снимется. Если урок не первый, журнал запишет «пришёл с этого урока».","Ýene basyň — bellik aýrylar. Birinji sapak däl bolsa, žurnal «şu sapakdan geldi» diýip ýazar.",
          "⋯  Другие отметки","⋯  Beýleki bellikler","Пропуск одного урока, опоздание, «пришёл с урока…» и карточка ученика.","Bir sapagy sypdyrmak, gijä galmak, «sapakdan geldi…» we okuwçynyň kartasy.",
          "Ученики по одному и две большие кнопки: «Здесь» и «Нет». Карточку можно смахнуть: вправо — здесь, влево — нет.","Okuwçylar ýeke-ýekeden we iki uly düwme: «Bar» we «Ýok». Kartany süýşürip bolýar: saga — bar, çepe — ýok.",
          "Если ошиблись, нажмите «Отменить» во всплывающей полосе внизу или «↶» вверху.","Ýalňyşsaňyz, aşakdaky «Yza al» ýa-da ýokardaky «↶» düwmesine basyň.",
          "Кнопка внизу журнала. Сначала покажет все сообщения — лишние можно снять галочкой.","Žurnalyň aşagyndaky düwme. Ilki ähli habarlary görkezer — artyklaryny aýryp bolýar.",
          "Класс открывается сам по расписанию (Настройки → Расписание классов). Время уроков определяется по часам телефона.","Synp tertip boýunça özi açylýar (Sazlamalar → Synplaryň sapak tertibi). Sapak wagty telefonyň sagadyndan alynýar.",
          "Показать подсказку в журнале","Žurnalda görkez","Подсказка снова появится в журнале","Görkezme žurnalda ýene peýda bolar");
        w("Язык рассылки","Habarlaryň dili","Так получат родители","Ene-atalar şeýle alar","Русский и туркменский вместе, в одном коротком SMS.","Rusça we türkmençe bilelikde, bir gysga SMS-de.",
          "SIM-карта для отправки","Ugratmak üçin SIM","Отправлять с карты","Haýsy SIM-den ugratmaly","SIM по умолчанию","Adaty SIM","SIM недоступна","SIM elýeterli däl","Шаблоны сообщений","Habar nusgalary",
          "Вставьте {имя}, {класс}, {день}, {дата}, {смена} или {урок} — они заменятся данными ученика. Номер урока нужен только для пропуска занятия.",
          "{имя} (at), {класс} (synp), {день} (gün), {дата} (sene), {смена} (çalşyk) ýa-da {урок} (sapak) ýazyň — olar okuwçynyň maglumatlary bilen çalşylar. Sapagyň belgisi diňe sapak sypdyrylanda gerek.",
          "Статус SMS виден в журнале рядом с учеником. При ошибке проверьте причину перед повторной отправкой.","SMS-iň ýagdaýy žurnalda okuwçynyň ýanynda görünýär. Ýalňyşlyk bolsa, gaýtadan ugratmazdan öň sebäbini barlaň.",
          "Текст сообщения","Habaryň teksti","Сбросить","Başdaky ýaly","Шаблон сохранён","Nusga ýatda saklandy",
          "Укажите {имя}. Уберите {урок} и неизвестные поля.","{имя} ýazyň. {урок} we näbelli meýdanlary aýryň.","Укажите {имя} и {урок}. Уберите неизвестные поля.","{имя} we {урок} ýazyň. Näbelli meýdanlary aýryň.",
          "Кому позвонить?","Kime jaň etmeli?","На этом устройстве нельзя позвонить","Bu enjamda jaň edip bolmaýar","Показывать имена родителей?","Ene-atalaryň atlaryny görkezmelimi?",
          "Если номер есть в контактах телефона, рядом с учеником будет имя, например «Мама Батыра». Контакты никуда не отправляются.","Belgi telefonyň kontaktlarynda bar bolsa, okuwçynyň ýanynda ady görkeziler, mysal üçin «Batyryň ejesi». Kontaktlar hiç ýere ugradylmaýar.",
          "Не сейчас","Häzir däl","Показывать","Görkez","Пропусков и опозданий за этот месяц нет.","Bu aýda sypdyrylan sapak we gijä galma ýok.","Родители","Ene-atalar","Позвонить","Jaň et",
          "Дней","Gün","Целых\nдней","Doly\ngün","Уроков","Sapak","Опоз-\nданий","Gijä\ngalma");
        w("Добавьте учеников в журнал","Žurnala okuwçy goşuň","Сохранить отчёт CSV","CSV hasabatyny sakla","Нет приложения для сохранения файла","Faýly saklamak üçin programma ýok","Чаще всех пропускают","Köp sypdyrýanlar",
          "Сначала ученики с наибольшим числом дней с пропусками. Целый день и отдельные уроки считаются раздельно. Нажмите на ученика для подробностей.",
          "Ilki iň köp gün sypdyran okuwçylar. Doly gün we aýry sapaklar aýratyn hasaplanýar. Jikme-jik görmek üçin okuwçynyň üstüne basyň.",
          "\ufeffМесяц;Класс;Ученик;Даты с пропусками;Полные дни;Отдельные уроки;Опоздания;По уважительной\r\n","\ufeffAý;Synp;Okuwçy;Sypdyrylan günler;Doly günler;Aýry sapaklar;Gijä galmalar;Esasly sebäpli\r\n",
          "Копия сохранена","Nusga ýatda saklandy","В файле имена учеников и телефоны родителей. Храните его в надёжном месте и не пересылайте посторонним.\n\nЧтобы восстановить: Настройки → «Восстановить из копии».",
          "Faýlda okuwçylaryň atlary we ene-atalaryň telefonlary bar. Ony ygtybarly ýerde saklaň we keseki adamlara ugratmaň.\n\nDikeltmek üçin: Sazlamalar → «Nusgadan dikelt».",
          "Не удалось сохранить копию","Nusgany saklap bolmady","Нет приложения для выбора файла","Faýl saýlamak üçin programma ýok","Это не копия журнала «Учитель онлайн»","Bu «Mugallym onlaýn» žurnalynyň nusgasy däl",
          "Восстановить журнал?","Žurnaly dikeltmelimi?","Восстановить","Dikelt","Копия повреждена","Nusga zaýalanypdyr","Не удалось восстановить","Dikeldip bolmady","Журнал восстановлен","Žurnal dikeldildi",
          "Повторите сохранение","Täzeden saklap görüň","Отчёт сохранён","Hasabat ýatda saklandy","Не удалось записать файл","Faýly ýazyp bolmady","Отметки восстановлены","Bellikler dikeldildi",
          "Все присутствуют?","Hemmesi barmy?","Да, все на месте","Hawa, hemmesi bar","Все присутствуют","Hemmesi bar",
          "Нет в школе • вся смена","Mekdepde ýok • tutuş çalşyk","Опоздал на этот урок","Şu sapaga gijä galdy","Пришёл с урока…","Sapakdan geldi…","Снять все отметки за смену","Çalşygyň ähli belliklerini aýyr","Карточка ученика","Okuwçynyň kartasy",
          "С какого урока пришёл?","Haýsy sapakdan geldi?","здесь","bar","отметки сняты","bellikler aýryldy");
        w("Контакты","Kontaktlar","Контакты недоступны. Введите номер вручную.","Kontaktlar elýeterli däl. Belgini el bilen ýazyň.","Не удалось получить номер. Введите вручную.","Belgini alyp bolmady. El bilen ýazyň.",
          "SMS отправлено","SMS ugradyldy","Ошибка SMS","SMS ýalňyşlygy","Часть SMS не ушла","SMS-iň bir bölegi gitmedi","Ожидаем ответ","Jogaba garaşylýar",
          "Радиомодуль выключен","Radio öçük","Пустое сообщение","Boş habar","Нет сети","Tor ýok","Достигнут лимит SMS","SMS çägi doldy","Отправка на короткий номер запрещена","Gysga belgä ugratmak gadagan",
          "Сбой отправки. Проверьте сеть и баланс","Ugradylmady. Tory we balansy barlaň","Нет разрешения","Rugsat ýok","Проверьте номер и SIM","Belgini we SIM-i barlaň",
          "Нет неудачных отправок","Şowsuz ugradylan ýok","Нет новых сообщений","Täze habar ýok","Только неудачные","Diňe şowsuzlar","Включить другие классы","Beýleki synplary hem goş","повтор","gaýtadan",
          "Проверьте номера и имена. Оператор может брать плату за каждую часть SMS.","Belgileri we atlary barlaň. Operator SMS-iň her bölegi üçin töleg alyp biler.",
          "Повтор после ошибки","Ýalňyşlykdan soň gaýtalamak","Сообщения родителям","Ene-atalara habarlar","Отправить","Ugrat","Выберите активную SIM для SMS","SMS üçin işjeň SIM saýlaň","Не удалось сохранить статус SMS","SMS ýagdaýyny saklap bolmady",
          "Фамилия и имя","Familiýasy we ady","Класс","Synp","Буква","Harp","Телефон родителя · по желанию","Ene-atasynyň telefony · islege görä","Второй родитель · по желанию","Ikinji ene-ata · islege görä",
          "«Ещё» сохранит ученика и оставит класс для следующего.","«Ýene» okuwçyny saklar we synpy indiki üçin galdyrar.","Новый ученик","Täze okuwçy",
          "От 2 до 60 символов","2-den 60 belgä çenli","От 1 до 12","1-den 12-ä çenli","Одна буква","Bir harp","Проверьте номер. После +993 нужно 8 цифр","Belgini barlaň. +993-den soň 8 san gerek","Проверьте номер","Belgini barlaň",
          "Этот номер уже указан","Bu belgi eýýäm ýazylypdyr","Уже есть в журнале","Žurnalda eýýäm bar","Общий номер родителя?","Ene-atanyň umumy belgisimi?","Одна семья","Bir maşgala","Удалить из журнала?","Žurnaldan pozmalymy?",
          "Нет доступа к контактам","Kontaktlara rugsat ýok","Журнал работает и без него, звонить тоже можно. Чтобы видеть имена родителей, разрешите «Контакты» в настройках приложения.",
          "Žurnal onsuz hem işleýär, jaň edip hem bolýar. Ene-atalaryň atlaryny görmek üçin programmanyň sazlamalarynda «Kontaktlara» rugsat beriň.","Открыть настройки","Sazlamalary aç","Откройте настройки телефона вручную","Telefonyň sazlamalaryny özüňiz açyň",
          "Без доступа к SIM используется карта Android по умолчанию.","SIM-e rugsat bolmasa, Android-iň adaty SIM-i ulanylýar.","Разрешение получено. Нажмите «Отправить» ещё раз.","Rugsat alyndy. «Ugrat» düwmesine ýene basyň.",
          "SMS не отправлены. Разрешите отправку SMS в настройках приложения.","SMS ugradylmady. Programmanyň sazlamalarynda SMS ugratmaga rugsat beriň.");
        w("Журнал работает без интернета","Žurnal internetsiz işleýär","Проверить обновления","Täzelenmeleri barla","Проверять раз в сутки","Günde bir gezek barla",
          "На GitHub отправляется только запрос о выпуске. Списки учеников и номера остаются на телефоне.","GitHub-a diňe täze wersiýa barada sorag ugradylýar. Okuwçylaryň sanawy we belgiler telefonda galýar.",
          "Проверка уже идёт","Barlag eýýäm dowam edýär","Проверяем GitHub…","GitHub barlanýar…","Установлена последняя версия","Iň soňky wersiýa gurnalan","Позже","Soň","Скачать","Göçür",
          "Не удалось проверить релиз. Проверьте доступ к GitHub.","Täze wersiýany barlap bolmady. GitHub-a girişi barlaň.","Скачиваем и проверяем APK…","APK göçürilýär we barlanýar…","Разрешение Android","Android rugsady",
          "Разрешите «Учитель онлайн» устанавливать приложения из этого источника и вернитесь назад.","«Mugallym onlaýn» programmasyna bu çeşmeden gurnamaga rugsat beriň we yza dolanyň.",
          "Не удалось открыть настройки установки","Gurnama sazlamalaryny açyp bolmady","Не удалось скачать или проверить обновление. Установка отменена.","Täzelenmäni göçürip ýa-da barlap bolmady. Gurnama ýatyryldy.",
          "Повторите проверку, когда разрешите установку","Gurnamaga rugsat berenizden soň täzeden barlaň","Не удалось проверить APK","APK barlap bolmady","Не удалось открыть установщик Android","Android gurnaýjysyny açyp bolmady");
        w("Закрыть перекличку","Ýoklamany ýap","Сейчас: нет в школе","Häzir: mekdepde ýok","Сейчас: нет на уроке","Häzir: sapakda ýok","Сейчас: опоздал","Häzir: gijä galdy","Назад","Yza","Дальше","Indiki",
          "Дальше, не меняя отметку","Indiki, belligi üýtgetmän","Отсутствуют","Gelmedikler","Проверить SMS родителям","Ene-atalara SMS barla","Вернуться в журнал","Žurnala dolan","Назад к ученикам","Okuwçylara dolan",
          "Смахните вправо — здесь, влево — нет","Saga süýşüriň — bar, çepe — ýok");
        // Видеоинструкция
        w("Учитель онлайн за 1 минуту","Mugallym onlaýn 1 minutda","1. Добавьте учеников","1. Okuwçylary goşuň","2. Составьте расписание","2. Sapak tertibini düzüň","3. Отмечайте одним нажатием","3. Bir basyşda belläň",
          "4. Или проведите перекличку","4. Ýa-da ýoklama geçiriň","5. Другие отметки — «⋯»","5. Beýleki bellikler — «⋯»","6. Ошиблись? Отмените","6. Ýalňyşdyňyzmy? Yza alyň","7. Сообщите родителям","7. Ene-atalara habar beriň","8. История и аналитика","8. Taryh we seljerme","Готово!","Taýýar!",
          "Короткая инструкция: как добавить учеников, отметить отсутствующих и сообщить родителям.","Gysga görkezme: okuwçylary goşmak, gelmedikleri bellemek we ene-atalara habar bermek.",
          "«Классы» → «＋ Ученик». Впишите фамилию и имя, класс, букву и телефон родителя. Кнопка «Ещё» сразу откроет следующего ученика.","«Synplar» → «＋ Okuwçy». Familiýasyny, adyny, synpyny, harpyny we ene-atasynyň telefonyny ýazyň. «Ýene» düwmesi indiki okuwçyny açar.",
          "«Настройки» → «Расписание классов». Укажите класс для каждого урока — во время урока журнал сам откроет нужный класс.","«Sazlamalar» → «Synplaryň sapak tertibi». Her sapak üçin synpy görkeziň — sapak wagtynda žurnal gerekli synpy özi açar.",
          "Нажмите на «Здесь» — ученик станет «Нет в школе». Нажмите ещё раз — снова «Здесь».","«Bar» belligine basyň — okuwçy «Mekdepde ýok» bolar. Ýene basyň — täzeden «Bar».",
          "Кнопка «Перекличка» показывает учеников по одному. Нажимайте «Здесь» или «Нет» либо смахивайте карточку.","«Ýoklama» düwmesi okuwçylary ýeke-ýekeden görkezýär. «Bar» ýa-da «Ýok» basyň, ýa-da kartany süýşüriň.",
          "Кнопка «⋯» рядом с учеником: пропуск одного урока, опоздание или «пришёл с урока…».","Okuwçynyň ýanyndaky «⋯» düwmesi: bir sapagy sypdyrmak, gijä galmak ýa-da «sapakdan geldi…».",
          "После каждой отметки внизу появляется «Отменить». Нажмите — и всё вернётся как было.","Her bellikden soň aşakda «Yza al» peýda bolýar. Basyň — hemmesi öňki ýaly bolar.",
          "Когда есть отсутствующие, внизу появится «Проверить SMS». Лишние сообщения снимите галочкой и нажмите «Отправить».","Gelmedik okuwçy bolsa, aşakda «SMS barla» peýda bolar. Artyk habarlary aýryň we «Ugrat» basyň.",
          "В «Истории» видно, кто отсутствовал в любой день. В «Аналитике» — кто чаще пропускает за месяц.","«Taryhda» islendik günüň gelmedikleri görünýär. «Seljermede» — aýda köp sypdyrýanlar.",
          "Пересмотреть инструкцию можно в любой момент: «Настройки» → «Видеоинструкция».","Görkezmäni islendik wagt täzeden görüp bilersiňiz: «Sazlamalar» → «Wideo görkezme».",
          "Аманов Батыр","Amanow Batyr","Атаева Огулджан","Ataýewa Oguljan","Бердыев Мерген","Berdiýew Mergen","Гельдыева Айна","Geldiýewa Aýna","Довлетов Сердар","Döwletow Serdar","Аманов Б.","Amanow B.",
          "Добрый день, Сельби Сапаровна","Gündiziňiz haýyrly, Selbi Saparowna","Сельби Сапаровна","Selbi Saparowna","Журнал посещаемости","Gatnaşyk žurnaly","и SMS родителям","we ene-atalara SMS","1 минута","1 minut",
          "Править","Düzet","Телефон родителя","Ene-atasynyň telefony","Как пользоваться за 1 минуту","1 minutda nädip ulanmaly",
          "1 нажатие → «Нет в школе»","1 basyş → «Mekdepde ýok»","Ещё раз → снова «Здесь»","Ýene bir gezek → täzeden «Bar»","Статус SMS виден у ученика","SMS ýagdaýy okuwçyda görünýär",
          "дней","gün","целых","doly","уроков","sapak","опозд.","gijä","Всё готово!","Hemmesi taýýar!","Пересмотреть ролик:","Täzeden görmek:","Настройки → Видеоинструкция","Sazlamalar → Wideo görkezme","Отметьте отсутствующих","Gelmedikleri belläň");

        w("РАБОТА","IŞ","ОФОРМЛЕНИЕ","GÖRNÜŞ","ЧАЩЕ ВСЕХ ПРОПУСКАЮТ","KÖP SYPDYRÝANLAR","Проверьте номера и имена.","Belgileri we atlary barlaň.","Какой класс на каком уроке","Haýsy synp haýsy sapakda");
        r("(\\d+) дн\\. с пропусками",m->m.group(1)+" gün sypdyrdy");
        r("(\\d)-я смена",m->nth(m.group(1))+" çalşyk");
        r("(\\d)-я смена начнётся в (.*)",m->nth(m.group(1))+" çalşyk "+m.group(2)+"-da başlar");
        r("Уроки закончились в (.*)",m->"Sapaklar "+m.group(1)+"-da gutardy");
        r("Перерыв · (\\d)-я смена в (.*)",m->"Arakesme · "+nth(m.group(1))+" çalşyk "+m.group(2)+"-da");
        r("перемена до (.*)",m->"arakesme "+m.group(1)+" çenli");
        r("[Уу]рок (\\d+)",m->nth(m.group(1))+" sapak");
        r("[Уу]рок (\\d+)(\\s*▾)",m->nth(m.group(1))+" sapak"+m.group(2));
        r("уроки ([\\d, ]+)",m->m.group(1)+" sapaklar");
        r("(\\d+) урок",m->nth(m.group(1))+" sapak");
        r("Нет на уроке № (\\d+)",m->nth(m.group(1))+" sapakda ýok");
        r("нет на уроке (\\d+)",m->nth(m.group(1))+" sapakda ýok");
        r("[Оо]поздал на урок (\\d+)",m->nth(m.group(1))+" sapaga gijä galdy");
        r("пришёл с (\\d+)-го урока",m->nth(m.group(1))+" sapakdan geldi");
        r("С (\\d+)-го урока",m->nth(m.group(1))+" sapakdan");
        r("(Доброе утро|Добрый день|Добрый вечер|Доброй ночи), (.*)",m->t(m.group(1))+", "+m.group(2));
        r("из (\\d+) на месте",m->"/ "+m.group(1)+" okuwçy bar");
        r("(\\d+) из (\\d+) на месте",m->m.group(2)+" okuwçydan "+m.group(1)+" bar");
        r("(\\d+) из (\\d+)",m->m.group(1)+" / "+m.group(2));
        r("Шаг (\\d+) из (\\d+)",m->m.group(1)+" / "+m.group(2)+" ädim");
        r("(.*) класс, на месте (\\d+) из (\\d+)",m->m.group(1)+" synp, "+m.group(3)+" okuwçydan "+m.group(2)+" bar");
        r("(✓ )?Нет · (\\d+)",m->(m.group(1)==null?"":"✓ ")+"Ýok · "+m.group(2));
        r("(.*) — (здесь|нет в школе|отметки сняты|нет на уроке \\d+|опоздал на урок \\d+|пришёл с \\d+-го урока)",m->t(m.group(1))+" — "+t(m.group(2)));
        r("(.*) — ((?:болезнь|семейные обстоятельства|соревнования или мероприятие|родители предупредили|другая уважительная причина)(?: · до \\d+ [а-я]+)?)",m->m.group(1)+" — "+t(m.group(2)));
        r("(\\d+) (ученик|ученика|учеников) в классе\\. Проверьте написание имени\\.",m->"Synpda "+m.group(1)+" okuwçy bar. Adyň ýazylyşyny barlaň.");
        r("(\\d+) ([а-я]{2,8})\\.?",m->{String x=month(m.group(2));return x==null?null:nth(m.group(1))+" "+x;});
        r("([а-я]+), (\\d+) ([а-я]+)",m->{String x=month(m.group(3));return x==null?null:nth(m.group(2))+" "+x+", "+t(m.group(1));});
        r("([А-Я][а-я]+) (\\d{4})",m->{String x=month(m.group(1));return x==null?null:x.substring(0,1).toUpperCase(Locale.ROOT)+x.substring(1)+" "+m.group(2);});
        r("([1-9]|1[0-2])(\\p{Lu}) (?:класс|КЛАСС)",m->m.group(1)+m.group(2)+" synp");
        r("Класс (\\d+\\p{L})",m->m.group(1)+" synp");
        r("(.*), учеников: (\\d+)",m->m.group(1)+", okuwçy: "+m.group(2));
        r("найдено: (\\d+)",m->"tapyldy: "+m.group(1));
        r("(\\d+) число",m->nth(m.group(1))+" güni");
        r("(\\d) смена",m->nth(m.group(1))+" çalşyk");
        w("Порядок учеников","Okuwçylaryň tertibi","Перетащите ученика за полоски справа. Или нажмите на имя и выберите номер.","Okuwçyny sagdaky çyzyklardan tutup süýşüriň. Ýa-da adyna basyp, belgisini saýlaň.",
          "По алфавиту","Elipbiý boýunça","На какое место?","Haýsy ýere?","Порядок сохранён","Tertip ýatda saklandy","Ученики уже по алфавиту","Okuwçylar eýýäm elipbiý boýunça","Вернуть порядок по алфавиту?","Elipbiý tertibine dolanmalymy?",
          "Ваш порядок для этого класса будет удалён.","Bu synp üçin siziň tertibiňiz pozular.","Там, где вы сами расставили учеников, сохранится ваш порядок.","Okuwçylary özüňiz tertiplän synplaryňyzda siziň tertibiňiz galar.");
        w("весь день","tutuş gün","болезнь","keselçilik","семейные обстоятельства","maşgala ýagdaýy","соревнования или мероприятие","ýaryş ýa-da çäre","родители предупредили","ene-atasy habar berdi","другая уважительная причина","başga esasly sebäp",
          "Болезнь","Keselçilik","Семейные обстоятельства","Maşgala ýagdaýy","Соревнования или мероприятие","Ýaryş ýa-da çäre","Родители предупредили","Ene-atasy habar berdi","Другая уважительная причина","Başga esasly sebäp",
          "Уважительная причина…","Esasly sebäp…","Уважительная причина","Esasly sebäp","До какого дня включительно?","Haýsy güne çenli (şol gün hem)?","Сегодня","Şu gün","3 дня","3 gün","Неделя","Hepde","Дата…","Sene…",
          "SMS родителям не отправится. Если ученик придёт раньше, отметьте «Здесь» — остальные дни снимутся сами.","Ene-atasyna SMS gitmez. Okuwçy ir gelse, «Bar» belläň — galan günler özi aýrylar.",
          "SMS не нужно","SMS gerek däl","Праздники и каникулы","Baýramlar we dynç alyş","В эти дни журнал показывает выходной","Bu günler žurnal dynç güni görkezýär","Пока ничего не добавлено.","Entek hiç zat goşulmady.",
          "Добавить","Goş","Добавить дни","Günleri goş","Первый день","Birinji gün","Последний день","Soňky gün","Последний день раньше первого","Soňky gün birinjiden öň","В эти дни не ставятся отметки и не приходят напоминания.","Bu günler bellik edilmeýär we ýatlatma gelmeýär.",
          "Напоминать о перекличке","Ýoklamany ýatlat","Уведомление в начале урока по расписанию","Tertip boýunça sapagyň başynda duýduryş","Начало урока","Sapagyň başy","Нажмите, чтобы провести перекличку","Ýoklama geçirmek üçin basyň",
          "Разрешите уведомления в настройках телефона","Telefonyň sazlamalarynda duýduryşlara rugsat beriň","Сначала заполните расписание классов","Ilki synplaryň sapak tertibini dolduryň",
          "Туркменский перевод в SMS","SMS-de türkmençe terjime","Включён: русский и туркменский в одном SMS","Açyk: bir SMS-de rusça we türkmençe","Выключен: только русский","Öçük: diňe rusça","Только туркменский","Diňe türkmençe","Удалить дни","Günleri poz");
        r("до (\\d+ [а-я]+)",m->t(m.group(1))+" çenli");
        r("Дней: (\\d+)",m->"Gün: "+m.group(1));
        r("(\\d+ [а-я]+) – (\\d+ [а-я]+)",m->t(m.group(1))+" – "+t(m.group(2)));
        r("По уважительной: (\\d+)",m->"Esasly sebäpli: "+m.group(1));
        r("опоздание на (\\d+) урок",m->nth(m.group(1))+" sapaga gijä galdy");
        r("пропуски: (.*)",m->"sypdyrylan sapaklar: "+m.group(1));
        r("Дней целиком: (\\d+)",m->"Doly gün: "+m.group(1));
        r("Отдельных уроков: (\\d+)",m->"Aýry sapak: "+m.group(1));
        r("Опозданий: (\\d+)",m->"Gijä galma: "+m.group(1));
        r("Пример: (.*)",m->"Mysal: "+m.group(1));
        r("Длина: (\\d+) SMS",m->"Uzynlygy: "+m.group(1)+" SMS");
        r("Только (.*)",m->"Diňe "+m.group(1));
        r("Отправить \\((\\d+)\\)",m->"Ugrat ("+m.group(1)+")");
        r("Отправляем SMS: (\\d+)\\. Статус появится у учеников\\.",m->"SMS ugradylýar: "+m.group(1)+". Ýagdaýy okuwçylaryň ýanynda görner.");
        r("(.*) класс\\. На один номер уходит одно общее сообщение\\.",m->m.group(1));
        r("урок (\\d+)\\. На один номер уходит одно общее сообщение\\.",m->nth(m.group(1))+" sapak. Bir belgä bir umumy habar gidýär.");
        r("(.*) · урок (\\d+)\\. Снять пропуски на этом уроке у всего класса\\? Опоздания и уважительные причины сохранятся\\.",m->m.group(1)+" · "+nth(m.group(2))+" sapak. Tutuş synp üçin bu sapagyň ýok belliklerini aýyrmalymy? Gijä galmalar we esasly sebäpler galar.");
        r("В копии учеников: (\\d+)\\..*",m->"Nusgada okuwçy: "+m.group(1)+".\n\nBu telefondaky häzirki žurnal nusgadaky maglumatlar bilen çalşylar.");
        r("Этот номер уже указан у следующих учеников:\n(.*)\nЕсли это одна семья.*",m->"Bu belgi şu okuwçylarda eýýäm bar:\n"+m.group(1)+"\nBir maşgala bolsa, olaryň SMS-leri birleşdiriler.");
        r("(.*)\nТакже удалятся отметки за все даты\\. Это нельзя отменить\\.",m->m.group(1)+"\nÄhli seneleriň bellikleri hem pozular. Muny yza alyp bolmaýar.");
        r("Сохранено • (.*)",m->"Ýatda saklandy • "+m.group(1));
        r("Добавлен: (.*)",m->"Goşuldy: "+m.group(1));
        r("Сохранено: (.*)",m->"Ýatda saklandy: "+m.group(1));
        r("Доступна версия (.*)",m->m.group(1)+" wersiýasy elýeterli");
        r("Скачать обновление с GitHub \\((\\d+) КБ\\)\\?.*",m->"Täzelenmäni GitHub-dan göçürmelimi ("+m.group(1)+" KB)? Faýl barlanandan soň Android gurnamagy tassyklamagy sorar.");
        r("Учитель онлайн (\\d.*)",m->"Mugallym onlaýn "+m.group(1));
        r("Ошибка SMS, код (.*)",m->"SMS ýalňyşlygy, kody "+m.group(1));
        r("Сменить урок\\. Сейчас урок (\\d+), (автоматически|вручную)",m->"Sapagy çalyş. Häzir "+nth(m.group(1))+" sapak, "+(m.group(2).startsWith("а")?"awtomatik":"el bilen"));
        r("(Позвонить родителям|Позвонить|Другие отметки|Править|Изменить данные): (.*)",m->(m.group(1).startsWith("Д")?"Beýleki bellikler":m.group(1).startsWith("П")&&m.group(1).startsWith("Поз")?"Jaň et":"Düzet")+": "+m.group(2));
        r("(.*): (Здесь|Нет в школе|Нет на уроке|Опоздал|Выходной)\\. Нажмите, чтобы отметить «(Здесь|Нет в школе)»\\. Удерживайте для других отметок",
            m->m.group(1)+": "+t(m.group(2))+". «"+t(m.group(3))+"» bellemek üçin basyň. Beýleki bellikler üçin basyp saklaň");
        r("Проверить SMS(\\s+·\\s+\\d+)",m->"SMS barla"+m.group(1));
        r("([\\d.]+) • 1-я смена •",m->m.group(1));
    }
}
