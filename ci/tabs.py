import re
import subprocess
import time
from xml.etree import ElementTree as ET

def shell(*args):
    return subprocess.check_output(['adb', 'shell', *args], text=True)

def screen():
    shell('uiautomator','dump','/sdcard/tabs.xml')
    return ET.fromstring(shell('cat','/sdcard/tabs.xml'))

for label, title in [('Классы','Классы'),('История','История'),('SMS','Настройки SMS'),('Ещё','Учитель онлайн'),('Журнал','Журнал')]:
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
    return next(node for node in root.iter('node') if node.get('text')==text)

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
