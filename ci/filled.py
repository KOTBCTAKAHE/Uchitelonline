"""Журнал с заполненным классом: снимки, перекличка, поиск и крупный текст."""
import json, os, re, subprocess, time
from xml.etree import ElementTree as ET
from xml.sax.saxutils import escape

APP='tm.uchitel.online'
PREFS=f'/data/data/{APP}/shared_prefs/journal.xml'
def adb(*args): return subprocess.check_output(['adb',*args],text=True)
def shell(*args): return adb('shell',*args)
def nodes():
    shell('uiautomator','dump','/sdcard/filled.xml')
    return list(ET.fromstring(shell('cat','/sdcard/filled.xml')).iter('node'))
def texts(): return [n.get('text') for n in nodes()]
def tap(label):
    found=[n for n in nodes() if label in (n.get('text'),n.get('content-desc'))]
    assert found,(label,texts())
    x,y,r,b=map(int,re.findall(r'\d+',found[-1].get('bounds')))
    shell('input','tap',str((x+r)//2),str((y+b)//2))
    time.sleep(.7)
def capture(name):
    with open(f'previews/{name}.png','wb') as out:
        subprocess.run(['adb','exec-out','screencap','-p'],stdout=out,check=True)

os.makedirs('previews',exist_ok=True)
subprocess.run(['adb','root'],check=True)
time.sleep(3)
adb('wait-for-device')
# Учебный день и урок фиксированы, чтобы проверка не зависела от даты запуска.
shell('settings','put','global','auto_time','0')
shell('date','122209302026.00')

NAMES=['Аманов Батыр','Атаева Огулджан','Бердыев Мерген','Гельдыева Айна','Довлетов Сердар','Иванова Мария',
       'Курбанов Ровшан','Мередова Джерен','Нурыев Арслан','Оразова Гозель']
pupils=[[f'p{i}',name,'7А' if i<8 else '8Б',f'+9936123450{i}',''] for i,name in enumerate(NAMES)]
def start(pupils=pupils,ui='ru',group='7А',**flags):
    shell('am','force-stop',APP)
    lines=[f'<string name="pupils">{escape(json.dumps(pupils,ensure_ascii=False))}</string>',f'<string name="group">{group}</string>',f'<string name="ui">{ui}</string>','<string name="teacher">Test Teacher</string>']
    lines+=[f'<boolean name="{k}" value="{str(v).lower()}" />' for k,v in {'tourSeen':True,'tipSeen':True,'contactsAsked':True,'autoCheck':False,**flags}.items()]
    with open('journal.xml','w',encoding='utf-8') as f:
        f.write("<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n"+'\n'.join(lines)+'\n</map>\n')
    owner=shell('stat','-c','%u:%g',f'/data/data/{APP}').strip()
    adb('push','journal.xml',PREFS)
    shell('chown',owner,PREFS); shell('chmod','660',PREFS); shell('restorecon',PREFS)
    shell('am','start','-W','-n',f'{APP}/tm.uchitel.Journal')

start()
time.sleep(.2)
capture('splash')
time.sleep(4)
assert 'из 8 на месте' in texts() and '8' in texts(),texts()
assert not any(t.startswith('Проверить SMS') for t in texts())
capture('class')
tap('Перекличка')
assert '1 из 8' in texts()
capture('roll')
for answer in ['Нет','Здесь','Опоздал','Нет','Здесь','Здесь','Здесь','Здесь']: tap(answer)
assert '6 из 8 на месте' in texts(),texts()
capture('roll_done')
tap('Вернуться в журнал')
assert 'из 8 на месте' in texts() and '6' in texts(),texts()
assert any(t.startswith('Проверить SMS') for t in texts())
time.sleep(1)
capture('class_marked')
tap(next(t for t in texts() if t.startswith('Проверить SMS')))
time.sleep(1)
capture('sms')
assert '22.12 Аманов Батыр (7А): нет в школе / mekdebe gelmedi' in texts(),texts()
tap('Отмена')
# Возврат к отсутствующему: «Здесь» должно снять отметку, предыдущие ответы сохраняются.
tap('Перекличка')
tap('Дальше, не меняя отметку')
tap('‹ Назад')
tap('Нет')
tap('Закрыть перекличку')
assert 'из 8 на месте' in texts() and '6' in texts(),texts()
# Карточку переклички можно смахнуть.
tap('Перекличка')
shell('input','swipe','60','240','290','240','250')
time.sleep(1)
assert '2 из 8' in texts(),texts()
shell('input','swipe','290','240','40','240','250')
time.sleep(1)
assert '3 из 8' in texts(),texts()
tap('Закрыть перекличку')
print('Swipes passed')
tap('Найти ученика')
assert 'Поиск' in texts(),texts()
capture('search')
tap('Закрыть поиск')
assert 'Поиск' not in texts()
print('Roll call and search passed')
start(big=True)
time.sleep(4)
capture('big')
tap('Перекличка')
capture('big_roll')
start(dark=True)
time.sleep(4)
capture('dark_class')
assert shell('pidof',APP).strip()
print('Large text and dark class passed')

# Служебный импорт: семь быстрых нажатий, выбор файла, подтверждение.
CLASSES={'format':'uchitel-class','version':1,'classes':[
    {'class':'7A','pupils':[{'name':'Аманов Батыр','phone':'65000009'},{'name':'Новый Ученик','phone':'+99361000077'}]},
    {'class':'9В','pupils':[{'name':'Вторая Ученица','phone':'61000078','phone2':'61000079'},{'name':'Без Номера','phone':'12'}]}]}
with open('uchitel-class.json','w',encoding='utf-8') as f: json.dump(CLASSES,f,ensure_ascii=False)
adb('push','uchitel-class.json','/sdcard/Download/uchitel-class.json')
shell('content','call','--uri','content://media','--method','scan_volume','--arg','external_primary')
start()
time.sleep(4)
tap('Настройки')
for _ in range(4): shell('input','swipe','160','500','160','100','150')
time.sleep(1)
credit=[n for n in nodes() if n.get('text')=='Учитель онлайн · Создано Самуэлем'][0]
x,y,r,b=map(int,re.findall(r'\d+',credit.get('bounds')))
shell('for i in 1 2 3 4 5 6 7; do input tap %d %d; done'%((x+r)//2,(y+b)//2))
time.sleep(1)
capture('service')
tap('Импорт классов из JSON')
time.sleep(4)
capture('picker')
tap('uchitel-class.json')
time.sleep(2)
capture('import')
message='\n'.join(texts())
for part in ('Новых учеников: 2','Обновятся телефоны: 1','Пропущено: 1','Без Номера: проверьте phone'): assert part in message,(part,message)
tap('Импортировать')
time.sleep(1)
capture('imported')
saved=shell('cat',PREFS)
assert '+99365000009' in saved and '+99361000079' in saved
people=json.loads(re.search(r'name="pupils">(.*?)</string>',saved,re.S).group(1).replace('&quot;','"'))
assert len(people)==12
assert next(p for p in people if p[1]=='Аманов Батыр')[0]=='p0'
assert {p[2] for p in people}=={'7А','8Б','9В'}
print('Class import passed')

# Вставка текста и QR.
def service():
    tap('Настройки')
    for _ in range(4): shell('input','swipe','160','500','160','100','150')
    time.sleep(1)
    shell('for i in 1 2 3 4 5 6 7; do input tap %d %d; done'%((x+r)//2,(y+b)//2))
    time.sleep(1)
def saved_people():
    data=shell('cat',PREFS)
    return json.loads(re.search(r'name="pupils">(.*?)</string>',data,re.S).group(1).replace('&quot;','"'))
start()
time.sleep(4)
service()
tap('Вставить текст')
field=[n for n in nodes() if n.get('class')=='android.widget.EditText'][-1]
l,t,rr,bb=map(int,re.findall(r'\d+',field.get('bounds')))
shell('input','tap',str((l+rr)//2),str((t+bb)//2))
time.sleep(1)
shell('input','text','7A'); shell('input','keyevent','66')
shell("input text 'Test%sOne;61000088;62000088'")
time.sleep(1)
capture('paste')
shell('input','keyevent','4')
time.sleep(1)
tap('Проверить')
capture('paste_check')
assert 'Новых учеников: 1' in '\n'.join(texts()),texts()
tap('Импортировать')
time.sleep(1)
assert ['Test One','7А','+99361000088','+99362000088'] in [p[1:] for p in saved_people()]
print('Text import passed')
adb('push','ci/class-qr.png','/sdcard/Pictures/class-qr.png')
shell('content','call','--uri','content://media','--method','scan_volume','--arg','external_primary')
shell('pm','grant',APP,'android.permission.CAMERA')
service()
tap('Сканировать QR')
time.sleep(4)
capture('scanner')
assert 'Сканировать QR' in texts(),texts()
print('Camera:',[t for t in texts() if 'амер' in t])
for attempt in range(6):
    tap('Выбрать картинку с QR')
    time.sleep(4)
    # В сетке нет названий, поэтому переключаем на список.
    if any(n.get('content-desc')=='List view' for n in nodes()): tap('List view')
    if 'class-qr.png' in texts(): break
    print('Picker is not ready:',[n.get('content-desc') for n in nodes() if n.get('content-desc')])
    shell('input','keyevent','4')
    shell('content','call','--uri','content://media','--method','scan_volume','--arg','external_primary')
    time.sleep(3)
capture('qr_picker')
tap('class-qr.png')
time.sleep(3)
capture('qr_check')
assert 'Обновятся телефоны: 3' in '\n'.join(texts()),texts()
tap('Импортировать')
time.sleep(1)
assert ['Аманов Батыр','7А','+99361000001','+99362000001'] in [p[1:] for p in saved_people()]
assert shell('pidof',APP).strip()
print('QR import passed')

# Имена родителей из контактов и звонок.
def contact(name,phone):
    shell('content','insert','--uri','content://com.android.contacts/raw_contacts','--bind','account_type:n:','--bind','account_name:n:')
    ids=re.findall(r'_id=(\d+)',shell('content','query','--uri','content://com.android.contacts/raw_contacts','--projection','_id'))
    raw=max(map(int,ids))
    for mime,value in (('name',name),('phone_v2',phone)):
        shell(f"content insert --uri content://com.android.contacts/data --bind raw_contact_id:i:{raw} --bind mimetype:s:vnd.android.cursor.item/{mime} --bind data1:s:'{value}'")
contact('Мама Батыра','8 61 23 45 00')
start(contactsAsked=False)
time.sleep(4)
capture('contacts_tip')
tap(next(n.get('content-desc') for n in nodes() if n.get('content-desc').startswith('Аманов Батыр: Здесь')))
tap('Показывать')
time.sleep(2)
capture('contacts_permission')
allow=[t for t in texts() if t.lower() in ('allow','разрешить')]
assert allow,texts()
tap(allow[0])
time.sleep(2)
capture('contacts_on')
assert 'Показывать имена родителей?' not in texts()
assert 'Мама Батыра' in texts(),texts()
tap(next(n.get('content-desc') for n in nodes() if n.get('content-desc').startswith('Атаева Огулджан: Здесь')))
shell('input','swipe','40','480','40','330','400')
time.sleep(1)
assert 'Позвонить родителям' in texts(),texts()
tap('Классы')
time.sleep(1)
capture('contacts_classes')
assert 'Мама Батыра' in texts(),texts()
tap('Аманов Батыр')
time.sleep(1)
capture('contacts_profile')
assert '+99361234500' in texts() and 'Мама Батыра' in texts(),texts()
tap('Позвонить: Мама Батыра · +99361234500')
time.sleep(3)
capture('dialer')
focus=shell('dumpsys','activity','activities')
assert re.search(r'(ResumedActivity|mFocusedApp).*dialer',focus),re.findall(r'.*ResumedActivity.*',focus)
print('Contacts and call passed')

# Весь интерфейс на туркменском: на экранах не должно остаться русских надписей.
TM=['Amanow Kerim','Çaryýewa Jeren','Öwezow Merdan','Şamyradowa Ogulnar','Ýazow Döwlet']
tm=[[f't{i}',n,'9Ç',f'+9936123460{i}' if i else '',''] for i,n in enumerate(TM)]
left=set()
def check(name=None):
    time.sleep(.5)
    for n in nodes():
        if n.get('package')!=APP: continue
        for t in (n.get('text'),n.get('content-desc')):
            # По-русски остаются текст самого SMS, пример с именем, поля шаблона {имя} и название языка.
            if re.search('[А-Яа-яЁё]',t) and t!='Русский' and 'нет в школе' not in t and 'нет на уроке' not in t and '{' not in t and not t.startswith('Mysal: '): left.add(t)
    if name: capture(name)
def back(): shell('input','keyevent','4'); time.sleep(.6)
def down(times=1):
    for _ in range(times): shell('input','swipe','160','500','160','120','250')
    time.sleep(.6)
start(pupils=tm,ui='tk',group='9Ç',tipSeen=False,contactsAsked=False)
time.sleep(.3); check('tm_splash')
time.sleep(4); check('tm_tip')
start(pupils=tm,ui='tk',group='9Ç')
time.sleep(4); check('tm_journal')
tap('Bar'); check('tm_marked')
desc=next(n.get('content-desc') for n in nodes() if n.get('content-desc').startswith('Beýleki bellikler'))
tap(desc); check('tm_marks'); back()
tap('2-nji sapak  ▾'); check(); back()
tap('Ýoklama'); check('tm_roll')
for _ in TM: tap('Bar')
check('tm_done'); tap('Žurnala dolan')
tap('Hemmesi bar'); check(); back()
tap('Bar'); tap(next(t for t in texts() if t.startswith('SMS barla'))); check('tm_sms'); back()
tap('Synplar'); check('tm_classes')
tap('Öwezow Merdan'); check('tm_profile'); tap('Üýtget'); check('tm_form'); back()
tap('Taryh'); check('tm_history'); tap('Tertipleme'); check(); back()
tap('Senäni saýla'); check(); back()
tap('Seljerme'); check('tm_stats'); down(); check()
tap('Sazlamalar'); check('tm_settings')
tap('Synplaryň sapak tertibi'); check('tm_timetable'); back()
tap('SMS · nusgalar we SIM'); check('tm_smsset'); down(); check(); down(); check(); back()
for _ in range(12):
    check()
    if 'Okuwçylary nädip bellemeli' in texts(): break
    # После настроек SMS список прокручен: возвращаемся к началу и идём короткими шагами.
    shell('input','swipe','160','450','160',str(900 if _==0 else 300),'300')
tap('Okuwçylary nädip bellemeli'); check('tm_guide'); back()
down(2); check('tm_about')
assert not left,sorted(left)
print('Turkmen interface passed')
for ui in ('ru','tk'):
    start(pupils=tm if ui=='tk' else pupils,ui=ui,group='9Ç' if ui=='tk' else '7А',tourSeen=False)
    time.sleep(3.4)
    for k in range(10):
        time.sleep(2.8); capture(f'tour_{ui}{k}')
        shell('input','tap','224','573')
