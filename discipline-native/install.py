from pathlib import Path
import xml.etree.ElementTree as ET
import shutil
import sys
root=Path(sys.argv[1])
source=Path(sys.argv[2])
java=root/'app/src/main/java/io/github/meowwei2008/nolen'
for name in ('NolenDisciplinePlugin.java','NolenBlockService.java'):
    shutil.copyfile(source/name,java/name)
p=java/'MainActivity.java'
s=p.read_text()
assert 'registerPlugin(NolenBackupPlugin.class);' in s
p.write_text(s.replace('registerPlugin(NolenBackupPlugin.class);','registerPlugin(NolenBackupPlugin.class);\n        registerPlugin(NolenDisciplinePlugin.class);'))
res=root/'app/src/main/res'
(res/'xml').mkdir(exist_ok=True)
shutil.copyfile(source/'nolen_block_service.xml',res/'xml/nolen_block_service.xml')
(res/'values/nolen_discipline.xml').write_text('<resources><string name="nolen_discipline_description">Nolen 自律封鎖：只判斷前景應用程式名稱，不讀取畫面內容。可在 Android 設定停用。</string></resources>')
p=root/'app/src/main/AndroidManifest.xml'
ET.register_namespace('android','http://schemas.android.com/apk/res/android')
ns='{http://schemas.android.com/apk/res/android}'
tree=ET.parse(p)
app=tree.getroot().find('application')
svc=ET.SubElement(app,'service',{ns+'name':'.NolenBlockService',ns+'exported':'true',ns+'label':'Nolen 學習紀律',ns+'permission':'android.permission.BIND_ACCESSIBILITY_SERVICE'})
ET.SubElement(ET.SubElement(svc,'intent-filter'),'action',{ns+'name':'android.accessibilityservice.AccessibilityService'})
ET.SubElement(svc,'meta-data',{ns+'name':'android.accessibilityservice',ns+'resource':'@xml/nolen_block_service'})
q=tree.getroot().find('queries')
if q is None:q=ET.SubElement(tree.getroot(),'queries')
for cat in ('android.intent.category.LAUNCHER','android.intent.category.HOME'):
    i=ET.SubElement(q,'intent')
    ET.SubElement(i,'action',{ns+'name':'android.intent.action.MAIN'})
    ET.SubElement(i,'category',{ns+'name':cat})
tree.write(p,encoding='utf-8',xml_declaration=True)
