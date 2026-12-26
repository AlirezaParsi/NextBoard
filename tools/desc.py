# desc.py ui.xml: the buttons of the keyboard with their names and places
import sys, xml.etree.ElementTree as E
seen=[]
for n in E.parse(sys.argv[1]).getroot().iter():
    a=n.attrib
    if a.get('package','').startswith('com.google.android.inputmethod') and (a.get('content-desc') or a.get('text')): seen.append((a['content-desc'] or a['text'])[:28]+a['bounds'].replace('][',' ').replace(',',':'))
print(' | '.join(seen))
