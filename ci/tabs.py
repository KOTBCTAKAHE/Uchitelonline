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
