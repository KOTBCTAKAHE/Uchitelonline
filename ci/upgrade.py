import re, subprocess, time, sys
from xml.etree import ElementTree as ET

def shell(*args):
    return subprocess.check_output(['adb','shell',*args],text=True)
def screen():
    shell('uiautomator','dump','/sdcard/test.xml')
    return list(ET.fromstring(shell('cat','/sdcard/test.xml')).iter('node'))
def point(n):
    x,y,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
    return str((x+r)//2),str((y+b)//2)
def tap(n):
    shell('input','tap',*point(n))
    time.sleep(.65)
def find(t):
    nodes=screen()
    matches=[n for n in nodes if n.get('text','').lower()==t.lower()]
    assert matches,(t,[n.get('text') for n in nodes])
    return matches[-1]
def launch():
    shell('am','start','-W','-n','tm.uchitel.online/tm.uchitel.Journal')
    time.sleep(4)
launch()
if sys.argv[1]=='seed':
    tap(find('＋ Ученик'))
    for i,value in enumerate(['Tester','10','B','61123456']):
        fields=[n for n in screen() if n.get('class')=='android.widget.EditText']
        tap(fields[i])
        shell('input','text',value)
        time.sleep(.4)
    tap(find('Сохранить'))
    find('Tester')
    print('3.1 pupil saved')
else:
    find('Tester')
    print('4.0 pupil retained')
    if shell('date','+%u').strip()!='7':
        tap(find('Здесь'))
        find('Нет в школе')
        tap(find('Отменить'))
        xy=point(find('Здесь'))
        shell('input tap '+' '.join(xy)+'; input tap '+' '.join(xy))
        time.sleep(.8)
        find('Нет на уроке')
        tap(find('Проверить SMS  ·  1'))
        find('+99361123456')
        shell('input','keyevent','4')
        tap(find('Все присутствуют'))
        tap(find('Да'))
        find('Здесь')
        print('Roll call, preview and undo passed')
    tap(find('Аналитика'))
    find('Сохранить отчёт CSV')
    print('Monthly report available')
