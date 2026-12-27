"""Two small books, written for the test."""
import zipfile
P="The road was quiet and the air was cool. A man walked slowly past the shops, which were still closed, and thought about the day ahead. "
c=lambda n,t:f"<html><head><title>x</title></head><body><h1>Chapter {n}</h1>{t}</body></html>"
one="".join(f"<p>{P*(1+i%3)}<i>He was in no hurry.</i></p>" for i in range(14))
two="<p>صبح کی ہوا ٹھنڈی تھی اور سڑک خاموش تھی۔ ایک آدمی آہستہ آہستہ چل رہا تھا اور آنے والے دن کے بارے میں سوچ رہا تھا۔</p><p>Then he came to the river.</p>"+"".join(f"<p>{P*2}</p>" for i in range(12))
with zipfile.ZipFile("/tmp/morning.epub","w") as z:
    z.writestr("mimetype","application/epub+zip"); z.writestr("META-INF/container.xml",'<container><rootfiles><rootfile full-path="a.opf"/></rootfiles></container>')
    z.writestr("a.opf",'<package><metadata><dc:title>The Morning Walk</dc:title><dc:creator>Test Writer</dc:creator></metadata><manifest><item id="a" href="1.xhtml"/><item id="b" href="2.xhtml"/></manifest><spine><itemref idref="a"/><itemref idref="b"/></spine></package>')
    z.writestr("1.xhtml",c("One",one)); z.writestr("2.xhtml",c("Two",two))
n=6; o=["<</Type/Catalog/Pages 2 0 R>>","<</Type/Pages/Count %d/Kids[%s]>>"%(n," ".join(f"{4+2*i} 0 R" for i in range(n))),"<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>"]
for i in range(n):
    s=f"BT /F 30 Tf 60 760 Td (Plan, page {i+1}) Tj ET\n"+"\n".join(f"BT /F 14 Tf 60 {710-24*k} Td (Line {k+1}. The work is done step by step and checked at the end.) Tj ET" for k in range(26))
    o+=[f"<</Type/Page/Parent 2 0 R/MediaBox[0 0 595 842]/Resources<</Font<</F 3 0 R>>>>/Contents {5+2*i} 0 R>>",f"<</Length {len(s)}>>stream\n{s}\nendstream"]
b=b"%PDF-1.4\n"; x=[]
for i,t in enumerate(o): x.append(len(b)); b+=f"{i+1} 0 obj\n{t}\nendobj\n".encode()
e=len(b); b+=f"xref\n0 {len(o)+1}\n0000000000 65535 f \n".encode()+"".join(f"{k:010d} 00000 n \n" for k in x).encode()+f"trailer<</Size {len(o)+1}/Root 1 0 R>>\nstartxref\n{e}\n%%EOF".encode()
open("/tmp/plan.pdf","wb").write(b)
