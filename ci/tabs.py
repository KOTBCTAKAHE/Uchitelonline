import os
import re
import subprocess
import time
from xml.etree import ElementTree as ET

def shell(*args):
    return subprocess.check_output(['adb', 'shell', *args], text=True)

def screen():
    shell('uiautomator','dump','/sdcard/tabs.xml')
    return ET.fromstring(shell('cat','/sdcard/tabs.xml'))

def skip_tour():
    for _ in range(3):
        nodes=[n for n in screen().iter('node') if n.get('text')=='Пропустить']
        if nodes:
            x,y,r,b=map(int,re.findall(r'\d+',nodes[0].get('bounds')))
            shell('input','tap',str((x+r)//2),str((y+b)//2))
            time.sleep(0.8)
            print('Video guide shown and skipped')
            return
        time.sleep(1)

# Первый запуск: сначала имя учителя, затем ролик.
os.makedirs('previews',exist_ok=True)
for _ in range(6):
    nodes=[n for n in screen().iter('node') if n.get('text')=='Как вас зовут?']
    if nodes: break
    time.sleep(1)
assert nodes,'Teacher name is not asked'
with open('previews/setup.png','wb') as out: subprocess.run(['adb','exec-out','screencap','-p'],stdout=out,check=True)
box=[n for n in screen().iter('node') if n.get('class')=='android.widget.EditText'][0]
x,y,r,b=map(int,re.findall(r'\d+',box.get('bounds')))
shell('input','tap',str((x+r)//2),str((y+b)//2))
time.sleep(.6)
shell("input text 'Test%sTeacher'")
time.sleep(.6)
def shot(name):
    with open('previews/'+name+'.png','wb') as out: subprocess.run(['adb','exec-out','screencap','-p'],stdout=out,check=True)
shot('setup_typed')
shell('input','keyevent','66')
time.sleep(1.5)
shot('setup_done')
print('Teacher name asked')
skip_tour()
shot('greeting')
assert any('Test Teacher' in n.get('text','') for n in screen().iter('node')),[n.get('text') for n in screen().iter('node')]

for label, title in [('Классы','Классы'),('История','История'),('Аналитика','Аналитика'),('Настройки','Настройки'),('Журнал','Журнал')]:
    nodes = [n for n in screen().iter('node') if n.get('text')==label]
    assert nodes, label
    x,y,r,b = map(int,re.findall(r'\d+',nodes[-1].get('bounds')))
    shell('input','tap',str((x+r)//2),str((y+b)//2))
    time.sleep(0.6)
    assert any(n.get('text')==title and n.get('package')=='tm.uchitel.online' for n in screen().iter('node')), title
    print('Opened',title)

def tap(node):
    x,y,r,b=map(int,re.findall(r'\d+',node.get('bounds')))
    shell('input','tap',str((x+r)//2),str((y+b)//2))
    time.sleep(.5)

def find(root, text):
    return next(node for node in root.iter('node') if node.get('text')==text or (not node.get('text') and node.get('content-desc')==text))

import os
os.makedirs('previews',exist_ok=True)
def capture(name):
    with open('previews/'+name+'.png','wb') as out:
        subprocess.run(['adb','exec-out','screencap','-p'],stdout=out,check=True)
capture('journal')
root=screen()
assert not any(n.get('text')=='Пон' for n in root.iter('node'))
tap(find(root,'История'))
root=screen()
for title in ['Пон','Вто','Сре','Чет','Пят','Суб']:
    find(root,title)
assert not any(n.get('text')=='Вос' for n in root.iter('node'))
tap(find(root,'Пон'))
root=screen()
find(root,'Отсутствовали · 0')
tap(find(root,'Сортировка'))
root=screen()
capture('sort')
tap(find(root,'Сначала младшие'))
def apply(root):
    buttons=[n for n in root.iter('node') if n.get('resource-id')=='android:id/button1' or n.get('text','').casefold()=='применить']
    assert buttons,[(n.get('text'),n.get('resource-id')) for n in root.iter('node')]
    print("Applying",buttons[0].get('text'))
    tap(buttons[0])
apply(screen())
find(screen(),'Отсутствовали · 0')
tap(find(screen(),'Сортировка'))
assert find(screen(),'Сначала младшие').get('checked')=='true'
apply(screen())
print('History week, day report and sorting passed')

def nav(title):
    tap([n for n in screen().iter('node') if n.get('text')==title][-1])
nav('Настройки')
tap(find(screen(),'Расписание классов'))
find(screen(),'2-я смена')
capture('timetable')
shell('input','keyevent','4')
tap(find(screen(),'SMS · шаблоны и SIM'))
tap(find(screen(),'Türkmençe'))
find(screen(),'Русский')
nav('Классы')
tap(find(screen(),'Добавить учеников'))
find(screen(),'Второй родитель · по желанию')
capture('pupil')
shell('input','keyevent','4')
print('Timetable, SMS language and parent fields passed')

nav('Настройки')
tap(find(screen(),'Тёмная тема'))
time.sleep(3)
nav('Классы')
tap(find(screen(),'Добавить учеников'))
find(screen(),'Новый ученик')
capture('night')
shell('input','keyevent','4')
print('Dark mode and screenshots passed')
