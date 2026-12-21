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
def start(**flags):
    shell('am','force-stop',APP)
    lines=[f'<string name="pupils">{escape(json.dumps(pupils,ensure_ascii=False))}</string>','<string name="group">7А</string>']
    lines+=[f'<boolean name="{k}" value="{str(v).lower()}" />' for k,v in {'tourSeen':True,'tipSeen':True,'autoCheck':False,**flags}.items()]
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
assert '7А · 8 из 8' in texts(),texts()
assert not any(t.startswith('Проверить SMS') for t in texts())
capture('class')
tap('Перекличка')
assert '1 из 8' in texts()
capture('roll')
for answer in ['Нет','Здесь','Опоздал','Нет','Здесь','Здесь','Здесь','Здесь']: tap(answer)
assert '6 из 8 на месте' in texts(),texts()
capture('roll_done')
tap('Вернуться в журнал')
assert '7А · 6 из 8' in texts(),texts()
assert any(t.startswith('Проверить SMS') for t in texts())
time.sleep(1)
capture('class_marked')
# Возврат к отсутствующему: «Здесь» должно снять отметку, предыдущие ответы сохраняются.
tap('Перекличка')
tap('Дальше, не меняя отметку')
tap('‹ Назад')
tap('Нет')
tap('Закрыть перекличку')
assert '7А · 6 из 8' in texts(),texts()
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
