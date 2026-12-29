# SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
# Copyright (c) 2026 jubenwei
"""Extract the supplied slideshow, including real prompts, blank patterns and answer pages."""
import sys,json,zipfile,re,hashlib
from pathlib import Path
from xml.etree import ElementTree as ET
src=Path(sys.argv[1])
assets=Path(__file__).resolve().parents[1]/'app/src/main/assets'
def extract(src):
    with zipfile.ZipFile(src) as z:
        assert not z.testzip()
        def get(n):
            xml=ET.fromstring(z.read(f'ppt/slides/slide{n}.xml'))
            return [s for shape in xml.findall('.//{*}sp') if (s:=''.join(shape.itertext()))]
        pages=sum(bool(re.fullmatch(r'ppt/slides/slide\d+\.xml',s)) for s in z.namelist())
        assert pages==310
        main=get(2)
        terms=[s for s in main if re.fullmatch('[七八九]年级[上下]册',s)]
        assert len(terms)==6
        result=[]; no=0
        for n in range(3,pages+1):
            q=get(n)
            if q[1]!='理解性默写':continue
            a=get(n+1)
            assert a[1]=='参考答案' and a[0]==q[0] and q[2:4]==a[2:4]
            term=terms.index(q[0].split('　')[0])+1
            if not result or result[-1]['name']!=q[2] or result[-1]['term']!=term:
                result.append(dict(term=term,name=q[2],by=q[3],extra='课外' in q[0],items=[]))
            i=4
            while i<len(q) and re.fullmatch('[0-9]{3}',q[i]):
                no+=1
                assert no==int(q[i]) and q[i:i+2]==a[i:i+2] and a[i+2] and q[i+2]
                result[-1]['items'].append(dict(no=no,page=n,q=q[i+1],blank=q[i+2],a=a[i+2]))
                i+=3
            assert i>4
        assert no==500 and len(result)==123
        for j in range(6):
            works=[w for w in result if w['term']==j+1]
            assert (len(works),sum(len(w['items']) for w in works))==[(19,68),(18,64),(27,102),(21,89),(23,116),(15,61)][j]
        return dict(sha256=hashlib.sha256(src.read_bytes()).hexdigest(),books=terms,works=result)
deck=extract(src)
out=assets/'deck.json'
if '--check' in sys.argv:
    assert json.loads(out.read_text('utf8'))==deck
else: out.write_text(json.dumps(deck,ensure_ascii=False,indent=1),encoding='utf8')
print('OK: 310 slides / 123 works / 500 prompts and matching answers')
