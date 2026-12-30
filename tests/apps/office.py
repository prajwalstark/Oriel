# What LibreOffice does, asked of it through its own interface for Python. Run by scripts/test_apps.sh with the python.exe
# that comes with LibreOffice:  python office.py <an empty directory>
# It makes a text, a sheet, slides and a drawing, saves each in LibreOffice's, Microsoft's and PDF formats, and reads them again.
import os, subprocess, sys, time, zipfile
import uno
from com.sun.star.awt import Point, Rectangle, Size
from com.sun.star.beans import PropertyValue
from com.sun.star.table import CellRangeAddress

out = os.path.abspath(sys.argv[1])
port = 20000 + os.getpid() % 20000  # of its own: several tests can run at once
url = lambda name: uno.systemPathToFileUrl(os.path.join(out, name))


def props(**values):
    return tuple(PropertyValue(k, 0, v, 0) for k, v in values.items())


office = subprocess.Popen([os.path.join(os.path.dirname(sys.executable), 'soffice.exe'), '--headless', '--norestore', '--nologo',
                           f'--accept=socket,host=127.0.0.1,port={port};urp;'])
local = uno.getComponentContext()
resolver = local.ServiceManager.createInstanceWithContext('com.sun.star.bridge.UnoUrlResolver', local)
for _ in range(240):
    try:
        context = resolver.resolve(f'uno:socket,host=127.0.0.1,port={port};urp;StarOffice.ComponentContext')
        break
    except Exception:
        time.sleep(0.5)
desktop = context.ServiceManager.createInstanceWithContext('com.sun.star.frame.Desktop', context)
opened = lambda what: desktop.loadComponentFromURL(what, '_blank', 0, props(Hidden=True))


def save(doc, name, **formats):
    for ending, name_of_filter in formats.items():
        doc.storeToURL(url(name + '.' + ending), props(FilterName=name_of_filter))
    doc.close(True)


def pdf(name):
    data = open(os.path.join(out, name), 'rb').read()
    return data[:5] == b'%PDF-' and b'%%EOF' in data[-32:] and len(data) > 4000


# Writer: styles, letters of several scripts, a table, a search
doc = opened('private:factory/swriter')
text, cursor = doc.Text, doc.Text.createTextCursor()
cursor.ParaStyleName = 'Heading 1'
text.insertString(cursor, 'A report', False)
text.insertControlCharacter(cursor, 0, False)
cursor.ParaStyleName = 'Standard'
for i in range(200):
    text.insertString(cursor, 'Line %d: the quick brown fox, Größe, 中文, Привет. ' % i, False)
    if i % 5 == 4:
        text.insertControlCharacter(cursor, 0, False)
table = doc.createInstance('com.sun.star.text.TextTable')
table.initialize(3, 2)
text.insertTextContent(cursor, table, False)
table.getCellByName('B3').setString('last cell')
find = doc.createReplaceDescriptor()
find.SearchString, find.ReplaceString = 'brown fox', 'red fox'
print('writer: replaced', doc.replaceAll(find), 'pages', doc.CurrentController.PageCount > 2)
save(doc, 'text', odt='writer8', docx='MS Word 2007 XML', pdf='writer_pdf_Export', rtf='Rich Text Format')
for ending in 'odt', 'docx', 'rtf':
    doc = opened(url('text.' + ending))
    s = doc.Text.String
    print('writer', ending, s.count('red fox'), 'Größe, 中文, Привет' in s, doc.TextTables.getByIndex(0).getCellByName('B3').String)
    doc.close(True)

# Calc: formulas, a chart, a large sheet
doc = opened('private:factory/scalc')
sheet = doc.Sheets.getByIndex(0)
rows = 20000
sheet.getCellRangeByPosition(0, 0, 1, rows - 1).setDataArray(tuple((float(i), float(i % 7)) for i in range(rows)))
for cell, formula in ('D1', '=SUM(A1:A20000)'), ('D2', '=SUMIF(B1:B20000;3;A1:A20000)'), ('D3', '=VLOOKUP(12345;A1:B20000;2;0)'), \
        ('D4', '=ROUND(STDEV(A1:A100);6)'), ('D5', '=TEXT(DATE(2026;12;26);"YYYY-MM-DD")'):
    sheet.getCellRangeByName(cell).Formula = formula
sheet.Charts.addNewByName('chart', Rectangle(8000, 1000, 12000, 8000), (CellRangeAddress(0, 0, 0, 1, 30),), False, False)
values = lambda s: ' '.join(s.getCellRangeByName('D%d' % i).String for i in range(1, 6))
print('calc:', values(sheet))
save(doc, 'sheet', ods='calc8', xlsx='Calc MS Excel 2007 XML', pdf='calc_pdf_Export')
for ending in 'ods', 'xlsx':
    doc = opened(url('sheet.' + ending))
    sheet = doc.Sheets.getByIndex(0)
    print('calc', ending, values(sheet), 'charts', sheet.Charts.Count)
    doc.close(True)

# Impress and Draw
for kind, name, filters in ('simpress', 'slides', dict(odp='impress8', pptx='Impress MS PowerPoint 2007 XML', pdf='impress_pdf_Export')), \
        ('sdraw', 'drawing', dict(odg='draw8', png='draw_png_Export', svg='draw_svg_Export', pdf='draw_pdf_Export')):
    doc = opened('private:factory/' + kind)
    pages = doc.DrawPages
    for i in range(3):
        page = pages.insertNewByIndex(i) if i else pages.getByIndex(0)
        for j, shape in enumerate(('RectangleShape', 'EllipseShape', 'TextShape')):
            s = doc.createInstance('com.sun.star.drawing.' + shape)
            s.Position, s.Size = Point(2000 + 3000 * j, 2000 + 2000 * j), Size(6000, 4000)
            page.add(s)
            if shape == 'TextShape':
                s.String = 'Page %d' % (i + 1)
            else:
                s.FillColor = 0x3399FF - 0x2000 * i
    save(doc, name, **filters)
doc = opened(url('slides.pptx'))
print('impress pptx', doc.DrawPages.Count, [s.String for s in doc.DrawPages.getByIndex(2) if s.supportsService('com.sun.star.drawing.Text') and s.String])
doc.close(True)
print('draw png', open(os.path.join(out, 'drawing.png'), 'rb').read(4)[1:], 'svg', '</svg>' in open(os.path.join(out, 'drawing.svg'), encoding='utf-8').read())
print('pdf', [pdf(n + '.pdf') for n in ('text', 'sheet', 'slides', 'drawing')],
      'zip', [zipfile.ZipFile(os.path.join(out, n)).testzip() for n in ('text.docx', 'sheet.xlsx', 'slides.pptx')])
try:
    desktop.terminate()
except Exception:
    pass
print('ended', office.wait(60))
