"""Generate OCX_Schema_merged_33.xsd from the official OCX schemas 3.0.0, 3.1.0, 3.2.0 and 3.3.0.

The 3.3.0 schema is the base; components that are missing in some versions are added and
marked with @de.cadoculus.ocxviewer.schemaversion.SchemaVersion(from=..., to=...) annox annotations
(or with comments where JAXB cannot carry an annotation). Hand-made merge decisions live
in overrides.py.

Usage (needs lxml):  python3 tools/xsd-merge/merge.py [output.xsd]
Default output:      ocx-viewer/src/main/resources/xsds/OCX_Schema_merged_33.xsd
"""
import os, sys
HERE=os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
XSDS=os.path.join(HERE,'..','..','ocx-viewer','src','main','resources','xsds')
import copy, sys
from lxml import etree
XSN='http://www.w3.org/2001/XMLSchema'; XS='{%s}'%XSN
ANNOX='http://jvnet.org/basicjaxb/xjc/annox'
VERS=['3.0.0','3.1.0','3.2.0','3.3.0']
FILES=[os.path.join(XSDS,v,'OCX_Schema.xsd') for v in ('v300','v310','v320','v330')]
MERGED_NS='https://3docx.org/fileadmin//ocx_schema//merged//OCX_Schema.xsd'
report=[]
def loc(n): return etree.QName(n).localname if isinstance(n.tag,str) else None
def strip(v): return v.split(':')[-1] if v else v
def key(n):
    l=loc(n)
    if l in ('element','attribute','attributeGroup','group'):
        return (l, strip(n.get('ref')) if n.get('ref') else n.get('name'))
    if l=='enumeration': return (l, n.get('value'))
    if n.get('name'): return (l, n.get('name'))
    if l in ('key','keyref','unique'): return (l,n.get('name'))
    return (l,)   # compositors, complexContent, extension, ... ; positional by kind
def kids(n):
    return [c for c in n if isinstance(c.tag,str) and loc(c)!='annotation']
def ann_text(frm,to,target):
    a=[]
    if frm: a.append('from="%s"'%frm)
    if to: a.append('to="%s"'%to)
    return '@de.cadoculus.ocxviewer.schemaversion.SchemaVersion(%s)'%', '.join(a)
def annotate(n, pres, target='field'):
    """pres: list of version indices where present"""
    frm = VERS[pres[0]] if pres[0]>0 else None
    to = VERS[pres[-1]] if pres[-1]<len(VERS)-1 else None
    if pres != list(range(pres[0],pres[-1]+1)):
        n.addprevious(etree.Comment(' NOTE: present only in versions %s '%', '.join(VERS[i] for i in pres)))
    if not frm and not to: return
    a=n.find(XS+'annotation')
    if a is None:
        a=etree.Element(XS+'annotation'); n.insert(0,a)
    ap=etree.SubElement(a,XS+'appinfo')
    an=etree.SubElement(ap,'{%s}annotate'%ANNOX); an.set('target',target); an.text=ann_text(frm,to,target)
    c=' %s%s%s '%('added with version '+frm if frm else '', ', ' if frm and to else '', 'removed after version '+to if to else '')
    n.addprevious(etree.Comment(c))
def note(n,msg):
    n.addprevious(etree.Comment(' '+msg+' '))
def path(n):
    p=[]
    while n is not None and loc(n)!='schema':
        k=key(n); p.append(':'.join(x for x in k if x)); n=n.getparent()
    return '/'.join(reversed(p))

def span(pres):
    """'added with version x, removed after version y' or 'present only in versions ...' for a list of version indices"""
    if pres != list(range(pres[0],pres[-1]+1)):
        return 'present only in versions %s'%', '.join(VERS[i] for i in pres)
    frm = VERS[pres[0]] if pres[0]>0 else None
    to = VERS[pres[-1]] if pres[-1]<len(VERS)-1 else None
    return '%s%s%s'%('added with version '+frm if frm else '', ', ' if frm and to else '', 'removed after version '+to if to else '')
def ranges(vals):
    """group {vidx: value} into 'x - y: value' parts"""
    parts=[]; idx=sorted(vals)
    j=0
    while j<len(idx):
        k=j
        while k+1<len(idx) and idx[k+1]==idx[k]+1 and vals[idx[k+1]]==vals[idx[j]]: k+=1
        r=VERS[idx[j]] if j==k else '%s - %s'%(VERS[idx[j]],VERS[idx[k]])
        parts.append((r,vals[idx[j]])); j=k+1
    return parts
def describe_manual(out, nodes, manual):
    """comment text for differences which are not merged automatically (the latest definition is kept)"""
    l=loc(out)
    if l in ('element','attribute') and set(manual)<= {'name','ref','type'} and 'ref' in manual:
        def form(n):
            return 'reference to the global %s %s'%(l,n.get('ref')) if n.get('ref') else 'local %s %s of type %s'%(l,n.get('name'),n.get('type'))
        return 'definition differs between versions: '+'; '.join('%s: %s'%(r,v) for r,v in ranges({i:form(n) for i,n in nodes.items()}))+'. The latest definition is used'
    txt=[]
    for a,vals in sorted(manual.items()):
        txt.append('%s: %s'%(a,', '.join('%s: %s'%(r,v if v is not None else '(none)') for r,v in ranges(vals))))
    return 'differs between versions, %s. The latest definition is used'%'; '.join(txt)

def merge_attrs(out, nodes, pres, parent_pres):
    """nodes: dict vidx->node. merge xml attributes into out"""
    l=loc(out)
    manual={}
    names=set()
    for n in nodes.values(): names|=set(n.attrib)
    for a in sorted(names):  # sorted: stable output between runs
        vals={i:nodes[i].get(a) for i in nodes}
        distinct=set(vals.values())
        if len(distinct)==1: continue
        hist=', '.join('%s:%s'%(VERS[i],vals[i]) for i in sorted(vals))
        if a=='minOccurs':
            out.set('minOccurs', str(min(int(v or 1) for v in vals.values())))
            if out.get('minOccurs')=='1': del out.attrib['minOccurs']
        elif a=='maxOccurs':
            mx=[ (10**9 if v=='unbounded' else int(v or 1)) for v in vals.values()]
            m=max(mx); out.set('maxOccurs','unbounded' if m==10**9 else str(m))
            if out.get('maxOccurs')=='1': del out.attrib['maxOccurs']
        elif a=='use':
            if any(v!='required' for v in vals.values()):
                if 'use' in out.attrib: del out.attrib['use']
        elif a=='default' and len({v for v in vals.values() if v is not None})==1 and all(v is not None or nodes[i].get('use')=='required' for i,v in vals.items()):
            # versions without the default declare the attribute as required, so the default never contradicts them
            out.set(a,[v for v in vals.values() if v is not None][0])
        elif a in ('fixed','default'):
            if a in out.attrib: del out.attrib[a]
        else:
            report.append('MANUAL attr %s @%s differs: %s'%(path(out),a,hist))
            manual[a]=vals
            continue
        note(out,'%s differs between versions (%s)'%(a,hist))
    if manual:
        note(out, describe_manual(out, nodes, manual))
    # child not present in all parent versions => optional
    if pres!=parent_pres:
        if l in ('element','group','sequence','choice','any'):
            out.set('minOccurs','0')
        if l=='attribute' and out.get('use')=='required':
            del out.attrib['use']

def merge(out, nodes, pres):
    """out: output node (copy of latest), nodes: {vidx: node}, pres: sorted list of vidx"""
    merge_attrs(out, nodes, pres, pres)  # self attrs; optionality handled by caller
    # children
    childlists={i:kids(nodes[i]) for i in pres}
    # check positional keys uniqueness
    def keyed(lst):
        d={}; cnt={}
        for c in lst:
            k=key(c)
            cnt[k]=cnt.get(k,0)+1
            d[k+(cnt[k],)]=c
        return d
    kd={i:keyed(childlists[i]) for i in pres}
    allkeys=[]
    # order: latest version order, then insert others after predecessor
    for i in reversed(pres):
        lst=list(kd[i].keys())
        for j,k in enumerate(lst):
            if k in allkeys: continue
            # find predecessor in lst present in allkeys
            pos=len(allkeys) if not allkeys else 0
            for p in reversed(lst[:j]):
                if p in allkeys: pos=allkeys.index(p)+1; break
            else:
                pos=0
            allkeys.insert(pos,k)
    latest=pres[-1]
    outkids=kids(out)
    outkd=keyed(outkids)
    # map from key to out child
    newchildren=[]
    for k in allkeys:
        cp=[i for i in pres if k in kd[i]]
        if k in outkd:
            oc=outkd[k]
        else:
            src=kd[cp[-1]][k]
            oc=copy.deepcopy(src)
        newchildren.append((k,oc,cp))
    # rebuild children: keep annotation + comments at front where possible
    # remove all non-annotation element children, then reinsert in order, preserving comments attached before them
    for c in outkids:
        out.remove(c) if c.getparent() is out else None
    # strip leftover comments (we'll lose some comments between children; keep them by not removing)
    for k,oc,cp in newchildren:
        out.append(oc)
        pth=path(oc)
        if pth in TAKE:
            v=TAKE[pth]
            src=kd[v][k] if v in kd else None
            nn=copy.deepcopy(src); out.replace(oc,nn)
            note(nn,TAKE_NOTE.get(pth,'definition taken from version %s, it is a superset of the other versions'%VERS[v]))
            continue
        nodes_k={i:kd[i][k] for i in cp}
        # compositor kind mismatch detection is implicit: different kinds produce different keys
        if cp!=pres:
            l=k[0]
            if l in ('element','attribute','group','attributeGroup'):
                merge_attrs(oc,nodes_k,cp,pres)
                if len(cp)>1: merge(oc,nodes_k,cp) if kids(oc) else None
                annotate(oc,cp,'field' if l in ('element','attribute') else 'field')
                if l in ('attributeGroup',):
                    report.append('CHECK attributeGroup ref partially present %s %s'%(path(oc),cp))
            elif l=='enumeration':
                annotate(oc,cp,'enum-constant')
            else:
                report.append('MANUAL structural: %s present in %s of %s'%(path(oc),[VERS[i] for i in cp],[VERS[i] for i in pres]))
                note(oc,'%s %s'%(l,span(cp)))
                merge_attrs(oc,nodes_k,cp,pres)
                if len(cp)>1: merge(oc,nodes_k,cp)
        else:
            merge(oc,nodes_k,cp)

import re
# root tag of the merged schema: merged namespace plus the jaxb/annox declarations
MROOT=('<xs:schema xmlns:xs="http://www.w3.org/2001/XMLSchema" xmlns:vc="http://www.w3.org/2007/XMLSchema-versioning"'
       ' xmlns:ocx="'+MERGED_NS+'" xmlns:unitsml="urn:oasis:names:tc:unitsml:schema:xsd:UnitsMLSchema_lite-0.9.18"'
       ' xmlns:jaxb="https://jakarta.ee/xml/ns/jaxb" xmlns:annox="http://jvnet.org/basicjaxb/xjc/annox"'
       ' jaxb:extensionBindingPrefixes="annox" targetNamespace="'+MERGED_NS+'"'
       ' elementFormDefault="qualified" attributeFormDefault="unqualified" vc:minVersion="1.0">')
def load(f):
    txt=open(f,encoding='utf-8',newline='').read().replace('\r\n','\n').replace('\r','\n')  # v300/v310 use CR line ends
    txt=re.sub(r'<xs:schema[^>]*>', lambda m: MROOT, txt, count=1)
    txt=re.sub(r'(<xs:import namespace="urn:oasis[^"]*" schemaLocation=")[^"]*"', r'\1unitsmlSchema_lite-0.9.18.xsd"', txt)
    txt=re.sub(r'https://3docx.org/fileadmin//ocx_schema//V3[0-9a-z]*//OCX_Schema.xsd', MERGED_NS, txt)
    return etree.ElementTree(etree.fromstring(txt.encode('utf-8').split(b'?>',1)[1] if txt.startswith('<?xml') else txt.encode('utf-8')))
from overrides import TAKE, TAKE_NOTE, post
trees=[load(f) for f in FILES]
roots=[t.getroot() for t in trees]
out=copy.deepcopy(roots[-1])
# top level
def topkids(r): return [c for c in r if isinstance(c.tag,str) and loc(c) not in ('annotation','import','include')]
tk=[{key(c):c for c in topkids(r)} for r in roots]
outk={key(c):c for c in topkids(out)}
order=[key(c) for c in topkids(out)]
for i in reversed(range(len(VERS)-1)):
    lst=[key(c) for c in topkids(roots[i])]
    for j,k in enumerate(lst):
        if k in outk: continue
        pred=None
        for p in reversed(lst[:j]):
            if p in outk: pred=p; break
        src=copy.deepcopy(tk[i][k])
        if pred is None: out.append(src)
        else: outk[pred].addnext(src)
        outk[k]=src
for k,oc in list(outk.items()):
    pres=[i for i in range(len(VERS)) if k in tk[i]]
    pth=path(oc)
    if pth in TAKE:
        nn=copy.deepcopy(tk[TAKE[pth]][k]); oc.getparent().replace(oc,nn); outk[k]=nn
        note(nn,TAKE_NOTE.get(pth,'definition taken from version %s, it is a superset of the other versions'%VERS[TAKE[pth]]))
        continue
    nodes={i:tk[i][k] for i in pres}
    if len(pres)>1: merge(oc,nodes,pres)
    if len(pres)<len(VERS):
        if k[0]=='complexType': annotate(oc,pres,'class')
        else:
            frm=VERS[pres[0]] if pres[0]>0 else None; to=VERS[pres[-1]] if pres[-1]<3 else None
            note(oc,'global %s %s: %s%s'%(k[0],k[1],'added with version '+frm if frm else '',' removed after version '+to if to else ''))
post(out, globals())
OUT=sys.argv[1] if len(sys.argv)>1 else os.path.join(XSDS,'OCX_Schema_merged_33.xsd')
etree.ElementTree(out).write(OUT,xml_declaration=True,encoding='UTF-8')
print('\n'.join(report))
