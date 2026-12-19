import copy
from lxml import etree
XSN='http://www.w3.org/2001/XMLSchema'; XS='{%s}'%XSN
NS={'xs':XSN}
TAKE={
 'simpleType:guid':1,
 'complexType:BracketParameters_T':3,
 'complexType:MaterialRef_T/complexContent/extension/attribute:refType':3,
 'complexType:PlateMaterialRef_T/complexContent/extension/attribute:refType':3,
 'complexType:CellBoundary_T/complexContent/extension/attribute:refType':3,
 'complexType:UnboundedSurfaceRef_T/complexContent/extension/attribute:refType':3,
 'element:WebStiffenerRef':3,
 'element:ConnectedBracketRef':3,
 'element:LugPlateRef':3,
}
REFTYPE_NOTE='version 3.0.0 declared the refType attribute on the element, from 3.1.0 on it is declared in the type; definition taken from version 3.3.0'
for e in ['BracketRef','ConnectionConfigurationRef','PillarRef','PlateRef','SurfaceRef','VesselRef']:
    TAKE['element:'+e]=3
TAKE_NOTE={
 'simpleType:guid':'guid: 3.0.0/3.1.0 use normalizedString with length 1..40, 3.2.0/3.3.0 restrict to the UUID pattern; the less strict 3.1.0 definition is used',
 'complexType:BracketParameters_T':'BracketParameters_T: until 3.2.0 a plain sequence, from 3.3.0 an extension of CatalogueBracketParameters_T (same elements, FeatureCope alternatively BracketCope); definition taken from version 3.3.0',
 'complexType:MaterialRef_T/complexContent/extension/attribute:refType':'refType: until 3.2.0 fixed ocx:Material, from 3.3.0 ocx:Material or ocx:MetallicMaterial',
 'complexType:PlateMaterialRef_T/complexContent/extension/attribute:refType':'refType: until 3.2.0 fixed ocx:Material, from 3.3.0 ocx:Material or ocx:MetallicMaterial',
 'complexType:CellBoundary_T/complexContent/extension/attribute:refType':'refType: until 3.2.0 fixed ocx:Panel, from 3.3.0 one of Panel, Plate, Stiffener, EdgeReinforcement, Pillar',
 'complexType:UnboundedSurfaceRef_T/complexContent/extension/attribute:refType':'refType: in 3.2.0 fixed ocx:Surface, from 3.3.0 ocx:Surface or ocx:SurfaceCollection',
 'element:WebStiffenerRef':'WebStiffenerRef: 3.0.0 type WebStiffenerRef_T, 3.1.0 anonymous extension of StiffenerRef_T, from 3.2.0 type WebStiffenerRef_T again; definition taken from version 3.3.0',
 'element:ConnectedBracketRef':'ConnectedBracketRef: 3.0.0 used the type ConnectedBracketRef_T (BracketRef_T + position), from 3.1.0 the same as anonymous type; definition taken from version 3.3.0',
 'element:LugPlateRef':'LugPlateRef: 3.0.0 declared ConnectionLength, DistanceAbove and refType on the element, 3.1.0 - 3.2.0 in LugPlaterRef_T, from 3.3.0 in LugPlateRef_T; definition taken from version 3.3.0',
}
for e in ['BracketRef','ConnectionConfigurationRef','PillarRef','PlateRef','SurfaceRef','VesselRef']:
    TAKE_NOTE['element:'+e]=REFTYPE_NOTE

def X(root,xp): return root.xpath(xp,namespaces=NS)
def one(root,xp):
    r=X(root,xp); assert len(r)==1,(xp,len(r)); return r[0]
def E(tag,**a):
    e=etree.Element(XS+tag)
    for k,v in a.items(): e.set(k,v)
    return e
def drop_annots(n):
    """remove SchemaVersion appinfo and the generated version comments in front of n"""
    a=n.find(XS+'annotation')
    if a is not None:
        for ap in a.findall(XS+'appinfo'):
            a.remove(ap)
        if len(a)==0: n.remove(a)
    p=n.getprevious()
    while p is not None and isinstance(p,etree._Comment) and ('added with version' in p.text or 'removed after version' in p.text or 'NOTE: present only' in p.text):
        q=p.getprevious(); p.getparent().remove(p); p=q

def post(root,g):
    annotate=g['annotate']; note=g['note']
    ct=lambda n: one(root,"xs:complexType[@name='%s']"%n)

    # --- ReferenceBase_T ---------------------------------------------------------------------
    rb=ct('ReferenceBase_T')
    for c in list(rb):
        if isinstance(c.tag,str) and c.tag!=XS+'annotation': rb.remove(c)
        elif isinstance(c,etree._Comment): rb.remove(c)
    loc=E('attribute',name='localRef',type='xs:IDREF')
    loc.append(etree.fromstring('<xs:annotation xmlns:xs="%s"><xs:documentation>A reference to a unique ID within the scope of this XML file. Optional in 3.0.0 (attribute group internalRefAttributes), required from 3.1.0 on.</xs:documentation></xs:annotation>'%XSN))
    guid=E('attribute',ref='ocx:GUIDRef')
    nm=E('attribute',name='name')
    nm.append(etree.fromstring('<xs:annotation xmlns:xs="%s"><xs:documentation>Custom property name (required in 3.0.0 only)</xs:documentation></xs:annotation>'%XSN))
    rb.append(loc); rb.append(guid); rb.append(nm)
    annotate(nm,[0])
    note(loc,'3.0.0: optional (attributeGroup internalRefAttributes), 3.1.0 - 3.3.0: required')
    note(guid,'3.0.0: optional (attributeGroup internalRefAttributes), 3.1.0 - 3.2.0: declared (partly required) in the derived types, 3.3.0: optional here and required in GUIDReferenceBase_T/GUIDBoundedRef_T. In the merged schema it is declared only here and optional.')

    # --- GUIDRef in derived types and the 3.3.0 GUID* base types --------------------------------
    def base_of(t):
        b=X(t,"xs:complexContent/*/@base"); return b[0].split(':')[-1] if b else None
    named={t.get('name'):t for t in X(root,'xs:complexType')}
    def is_ref(t):
        seen=set()
        while t is not None and t.get('name') not in seen:
            seen.add(t.get('name'))
            b=base_of(t)
            if b=='ReferenceBase_T': return True
            t=named.get(b)
        return False
    reftypes=[t for t in X(root,'//xs:complexType') if is_ref(t) and t.get('name') not in ('GUIDReferenceBase_T','GUIDBoundedRef_T')]
    for t in reftypes:
        for a in X(t,".//xs:extension/xs:attribute[@ref='ocx:GUIDRef']"):
            drop_annots(a)
            note(a,'GUIDRef was declared here in some versions, now inherited from ReferenceBase_T')
            a.getparent().remove(a)
        for ext in X(t,"xs:complexContent/xs:extension[@base='ocx:GUIDReferenceBase_T' or @base='ocx:GUIDBoundedRef_T']"):
            old=ext.get('base'); new='ocx:ReferenceBase_T' if old=='ocx:GUIDReferenceBase_T' else 'ocx:BoundedRef_T'
            p=ext.getprevious()
            if isinstance(p,etree._Comment) and p.text.startswith(' differs between versions, base'): ext.getparent().remove(p)
            ext.set('base',new)
            note(ext,'3.3.0 derives from %s (GUIDRef required), 3.0.0 - 3.2.0 from %s'%(old,new))

    # --- Bracket_T: flatten the 3.3.0 choice into one sequence --------------------------------
    bt=ct('Bracket_T'); ext=one(bt,'xs:complexContent/xs:extension')
    for c in list(ext):
        if not isinstance(c.tag,str) or c.tag in (XS+'sequence',XS+'choice'): ext.remove(c)
    seq=E('sequence'); ext.insert(0,seq)
    spec=[('BracketParameters',None,[0,1,2,3]),('CatalogueBracketRef',None,[3]),('Transformation',None,[3]),
          ('PlateMaterial',None,None),('Offset','0',None),('OuterContour',None,None),('UnboundedGeometry','0',None),
          ('LimitedBy','0',None),('Support1Limit',None,[3]),('Support2Limit',None,[3]),('Support3Limit',None,[3]),
          ('Support4Limit',None,[3]),('Support5Limit',None,[3]),('CutBy','0',None),('InnerContour','0',None),('StiffenedBy','0',None)]
    for name,mn,pres in spec:
        e=E('element',ref='ocx:'+name)
        if mn or pres: e.set('minOccurs','0')
        if name=='InnerContour': e.set('maxOccurs','unbounded')
        seq.append(e)
        if pres and pres!=[0,1,2,3]: annotate(e,pres)
    note(seq,'3.0.0 - 3.2.0: one sequence; 3.3.0: choice between a parametric bracket (BracketParameters ... BracketTopology) and a catalogue bracket (CatalogueBracketRef, Transformation, ... BracketSupports). Flattened into one sequence of optional elements for code generation')
    note(seq,'BracketParameters is required until 3.2.0, PlateMaterial and OuterContour in all versions')

    # --- BulbFlat_T ---------------------------------------------------------------------------
    bf=ct('BulbFlat_T'); s=one(bf,'xs:sequence')
    ch=one(s,'xs:choice'); fw=one(s,"xs:element[@ref='ocx:FlangeWidth']")
    w=copy.deepcopy(one(ch,"xs:element[@ref='ocx:Width']")); w.set('minOccurs','0')
    for c in list(ch.itersiblings(preceding=True)):
        if isinstance(c,etree._Comment) and c.getnext() is ch: s.remove(c); break
    s.remove(ch)
    fw.addprevious(w); annotate(w,[3])
    drop_annots(fw); fw.set('minOccurs','0')
    note(fw,'3.0.0 - 3.1.0: optional, 3.2.0: required, 3.3.0: required choice between Width and FlangeWidth')

    # --- Ellipse_T ----------------------------------------------------------------------------
    el=ct('Ellipse_T'); ext=one(el,'xs:complexContent/xs:extension')
    old=[c for c in ext if not isinstance(c.tag,str) or c.tag in (XS+'sequence',XS+'choice')]
    h=copy.deepcopy(one(ext,".//xs:choice/xs:sequence/xs:element[@ref='ocx:Height']"))
    wd=copy.deepcopy(one(ext,".//xs:choice/xs:sequence/xs:element[@ref='ocx:Width']"))
    for c in old: ext.remove(c)
    seq=E('sequence'); ext.insert(0,seq)
    for e in (h,wd): e.set('minOccurs','0'); seq.append(e); annotate(e,[3])
    for n in ('MajorDiameter','MinorDiameter'):
        e=E('element',ref='ocx:'+n,minOccurs='0'); seq.append(e)
    note(seq,'3.2.0: sequence(MajorDiameter, MinorDiameter); 3.3.0: choice of (Height, Width) or (MajorDiameter, MinorDiameter). Flattened into one sequence of optional elements')

    # --- PlateCutBy_T -------------------------------------------------------------------------
    pc=ct('PlateCutBy_T')
    for cc in X(pc,'xs:complexContent'):
        p=cc.getprevious()
        while p is not None and isinstance(p,etree._Comment):
            q=p.getprevious(); pc.remove(p); p=q
        pc.remove(cc)
    drop_annots(one(pc,'xs:choice'))
    ic=one(pc,"xs:choice/xs:element[@ref='ocx:InnerContour']"); drop_annots(ic)
    note(ic,'InnerContour: 3.0.0 (inherited from CutBy_T), 3.2.0 and 3.3.0; not in 3.1.0')
    note(one(pc,'xs:choice'),'3.0.0: extension of CutBy_T (choice Hole2DContour/InnerContour) plus SlotContour; from 3.1.0 a choice of Hole2DContour, OuterContour (3.1.0) or InnerContour (3.2.0+), SlotContour')

    # --- XRefPlanes: keep the CZ customisation (no substitution group) ------------------------
    xr=one(root,"xs:element[@name='XRefPlanes']")
    del xr.attrib['substitutionGroup']
    p=xr.getprevious()
    if isinstance(p,etree._Comment) and p.text.startswith(' differs between versions, substitutionGroup'): root.remove(p)
    note(xr,'CZ JAXB Does not generate the desired code for substitution groups so we define each element explicitly (substitutionGroup="ocx:ReferencePlane" removed)')
    d=one(xr,".//xs:element[@ref='ocx:DistanceToAP']"); drop_annots(d)
    note(d,'DistanceToAP: in 3.0.0, 3.2.0 and 3.3.0; not in 3.1.0')
    sq=d.getparent(); drop_annots(sq)

    # --- types which are 3.3.0 only by name, but carry content of all versions ------------------
    for n,txt in (('CatalogueBracketParameters_T','new in 3.3.0, holds the former BracketParameters_T elements of all versions'),
                  ('LugPlateRef_T','new name in 3.3.0 for LugPlaterRef_T (3.1.0 - 3.2.0), used for the LugPlateRef of all versions')):
        t=ct(n); drop_annots(t); note(t,txt)

    # --- elements which moved into a base type -----------------------------------------------
    for tname,ename,txt in (('Plane3D_T','Normal','Normal: declared in Plane3D_T in 3.0.0 - 3.1.0, from 3.2.0 inherited from Surface_T. Only the Surface_T declaration is kept, so the 3.0.0 - 3.1.0 order (Origin before Normal) is not schema valid against this merged schema; JAXB unmarshalling does not depend on the order'),
                            ('GridRef_T','Offset','Offset: 3.0.0 - 3.1.0 declare it only here; 3.2.0 - 3.3.0 inherit Offset from BoundedRef_T and additionally declare an optional Offset here. Only the BoundedRef_T declaration is kept')):
        e=one(ct(tname),".//xs:sequence/xs:element[@ref='ocx:%s']"%ename)
        drop_annots(e); note(e,txt)
        sq=e.getparent(); sq.remove(e)
        if len([c for c in sq if isinstance(c.tag,str)])==0:
            for c in list(sq): sq.addprevious(c) if isinstance(c,etree._Comment) else None
            sq.getparent().remove(sq)

    # --- untyped elements in the official schemas ------------------------------------------------
    vta=one(root,"xs:element[@name='VoluntaryThicknessAddition']")
    vta.set('type','ocx:Quantity_T')
    note(vta,'VoluntaryThicknessAddition has no type in the official 3.2.0 and 3.3.0 schemas (xs:anyType), probably an oversight: '
             'all sibling elements (RenewalThickness, VoluntaryFlangeThicknessAddition, VoluntaryWebThicknessAddition) are ocx:Quantity_T. '
             'Typed as ocx:Quantity_T here so JAXB generates a QuantityT property')

    post2(root,g)
    # --- annox cannot annotate elements which JAXB folds into a list property (repeated choice) ---
    AN='{http://jvnet.org/basicjaxb/xjc/annox}annotate'
    for an in list(root.iter(AN)):
        el=an.getparent().getparent().getparent()
        if el.tag!=XS+'element' or an.get('target')!='field': continue
        rep=False; p=el.getparent()
        while p is not None and p.tag in (XS+'choice',XS+'sequence'):
            if p.tag==XS+'choice' and p.get('maxOccurs','1')!='1': rep=True
            p=p.getparent()
        if not rep: continue
        ap=an.getparent(); a=ap.getparent(); a.remove(ap)
        if len(a)==0: el.remove(a)
        prev=el.getprevious()
        txt=' %s (not annotated: part of a repeated choice, JAXB maps it to a shared list property) '%an.text
        if isinstance(prev,etree._Comment): prev.text=prev.text.rstrip()+';'+txt
        else: el.addprevious(etree.Comment(txt))
    # --- header ------------------------------------------------------------------------------
    root.insert(0, etree.Comment(' cz: this is not an official OCX schema, but a merged schema for JAXB code generation. '
        'It contains everything from the OCX schema versions 3.0.0, 3.1.0, 3.2.0 and 3.3.0. Elements, attributes and types '
        'which are not part of all versions are annotated with @de.cadoculus.ocxviewer.schemaversion.SchemaVersion(from=..., to=...), '
        'all other differences are documented in comments. Generated by merging the official schemas, see the comments for manual decisions. '))
    # --- pretty print ------------------------------------------------------------------------
    for n in root.iter():
        if n.tail is not None and not n.tail.strip(): n.tail=None
        if isinstance(n.tag,str) and n.text is not None and not n.text.strip() and len(n): n.text=None
    etree.indent(root, space='    ')

def post2(root,g):
    annotate=g['annotate']; note=g['note']
    bc=one(root,"xs:complexType[@name='CatalogueBracketParameters_T']//xs:element[@ref='ocx:BracketCope']")
    annotate(bc,[3])
