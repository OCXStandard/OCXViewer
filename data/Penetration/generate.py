#!/usr/bin/env python3
"""Writes penetrations_v330.3docx, the hand made test data of the penetration page. Header, coordinate system,
material and units are taken from data/Endcut/endcuts_v330.3docx. Run from the repository root."""
import re
import uuid

source = open('data/Endcut/endcuts_v330.3docx', encoding='utf-8').read()


def between(start, end):
    a = source.index(start)
    return source[a:source.index(end, a) + len(end)]


def guid(key):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, 'ocxviewer/penetrations/' + key))


def mm(name, value):
    return f'<ocx:{name} numericvalue="{value}" unit="Umm" />'


def ref(name, target, kind, inner=''):
    # localRef is required and an IDREF of the schema: an unresolved reference points to a unit and an unknown GUID
    local = f'localRef="{"Um" if target.startswith("no_such") else target}" '
    attributes = f'{local}ocx:GUIDRef="{guid(target)}" ocx:refType="ocx:{kind}"'
    return f'<ocx:{name} {attributes}>{inner}</ocx:{name}>' if inner else f'<ocx:{name} {attributes} />'


def penetration(ident, name, position, slot_type, asymmetric, height, width, upper, connection=None, lower=None,
                lugs=(), plate='pl1', tightness='NonTight'):
    slot = mm('Height', height) + mm('Width', width) + mm('UpperRadius', upper)
    if connection is not None:
        slot += mm('ConnectionLength', connection)
    if lower is not None:
        slot += mm('LowerRadius', lower)
    for target, length, distance in lugs:
        slot += ref('LugPlateRef', target, 'Plate', mm('ConnectionLength', length) + mm('DistanceAbove', distance))
    return (f'<ocx:Penetration id="{ident}" name="{name}" ocx:tightness="{tightness}">\n'
            + ref('PlateRef', plate, 'Plate') + '\n'
            + f'<ocx:Point3D coordinates="{position}" unit="Um" />\n'
            + f'<ocx:SlotParameters ocx:slotType="{slot_type}" asymmetric="{str(asymmetric).lower()}">{slot}'
            + '</ocx:SlotParameters>\n</ocx:Penetration>\n')


def mass():
    return ('<ocx:MassProperties>\n<ocx:MouldedDryWeight numericvalue="100" unit="UKg" />\n'
            '<ocx:MouldedCenterOfGravity coordinates="0 0 0" unit="Um" />\n</ocx:MassProperties>\n')


def member(tag, ident, name, section, start, end, web, flange, penetrations):
    trace = (f'<ocx:TraceLine>\n<ocx:CompositeCurve3D id="{ident}_cc" ocx:GUIDRef="{guid(ident + "cc")}">\n'
             f'<ocx:CurveLength numericvalue="5" unit="Um" />\n'
             f'<ocx:Line3D id="{ident}_line" ocx:GUIDRef="{guid(ident + "line")}">\n'
             f'<ocx:CurveLength numericvalue="5" unit="Um" />\n<ocx:StartPoint coordinates="{start}" unit="Um" />\n'
             f'<ocx:EndPoint coordinates="{end}" unit="Um" />\n</ocx:Line3D>\n</ocx:CompositeCurve3D>\n'
             '</ocx:TraceLine>\n')
    offsets = mm('OffsetU', 0) + mm('OffsetV', 0)
    material = ref('MaterialRef', 'steel1', 'Material').replace(guid('steel1'), steel_guid)
    references = material + '\n' + ref('SectionRef', section, 'BarSection', offsets) + '\n'
    inclination = (f'<ocx:Inclination>\n<ocx:WebDirection direction="{web}" />\n'
                   f'<ocx:FlangeDirection direction="{flange}" />\n'
                   f'<ocx:Position coordinates="{start}" unit="Um" />\n</ocx:Inclination>\n')
    body = trace + references if tag == 'Stiffener' else references + trace
    return (f'<ocx:{tag} id="{ident}" name="{name}" ocx:GUIDRef="{guid(ident)}">\n' + mass() + body + inclination
            + ''.join(penetrations) + f'</ocx:{tag}>\n')


def longitudinal(ident, name, section, y, penetrations):
    return member('Stiffener', ident, name, section, f'0 {y} 0', f'5 {y} 0', '0 0 1', '0 1 0', penetrations)


def plate(ident, name, y0, y1, z0, z1, x=2.5):
    corners = [(y0, z0), (y1, z0), (y1, z1), (y0, z1)]
    lines = ''
    for i, (a, b) in enumerate(zip(corners, corners[1:] + corners[:1])):
        length = ((a[0] - b[0]) ** 2 + (a[1] - b[1]) ** 2) ** 0.5
        lines += (f'<ocx:Line3D id="{ident}_l{i}" ocx:GUIDRef="{guid(ident + "l" + str(i))}">\n'
                  f'<ocx:CurveLength numericvalue="{length:.4f}" unit="Um" />\n'
                  f'<ocx:StartPoint coordinates="{x} {a[0]:.4f} {a[1]:.4f}" unit="Um" />\n'
                  f'<ocx:EndPoint coordinates="{x} {b[0]:.4f} {b[1]:.4f}" unit="Um" />\n</ocx:Line3D>\n')
    return (f'<ocx:Plate id="{ident}" name="{name}" ocx:GUIDRef="{guid(ident)}" ocx:functionType="SHELL">\n'
            + mass() + f'<ocx:NetArea numericvalue="{(y1 - y0) * (z1 - z0):.4f}" unit="Um2" />\n'
            + f'<ocx:OuterContour>\n{lines}</ocx:OuterContour>\n'
            + '<ocx:PlateMaterial localRef="steel1" ocx:GUIDRef="' + steel_guid + '" ocx:refType="ocx:Material">\n'
            + mm('Thickness', 10) + '\n</ocx:PlateMaterial>\n</ocx:Plate>\n')


steel_guid = re.search(r'<ocx:Steel id="steel1"[^>]*ocx:GUIDRef="([^"]+)"', source).group(1)

t_bar = [
    penetration('pen_u', 'Open symmetric', '2.5 -3 0', 'Open', False, 160, 140, 30, tightness='WaterTight'),
    penetration('pen_slit_sym', 'Slit symmetric', '1.5 -3 0', 'Slit', False, 160, 120, 15, 40, 10),
]
l_bar = [
    penetration('pen_asym', 'Open asymmetric with lug', '2.5 -2 0', 'Open', True, 140, 120, 25, 40, 15,
                lugs=[('lug1', 80, 10)]),
    penetration('pen_slit_asym', 'Slit asymmetric', '1.5 -2 0', 'Slit', True, 130, 120, 15, 35, 10),
    penetration('pen_direct', 'Direct connected', '3.5 -2 0', 'Direct', True, 150, 120, 20, 60, 15),
    penetration('pen_direct_open', 'Direct without connection length', '4.5 -2 0', 'Direct', False, 140, 110, 25),
]
bulb = [
    penetration('pen_mismatch', 'Symmetric slot on bulb flat', '2.5 -1 0', 'Open', False, 180, 90, 20),
    penetration('pen_two_lugs', 'Two lug plates', '1.5 -1 0', 'Open', True, 180, 100, 25, 60, 15,
                lugs=[('lug2', 90, 10), ('lug3', 50, 10)]),
    penetration('pen_unresolved', 'Unresolved plate', '3.5 -1 0', 'Open', True, 180, 100, 25, 60, 15,
                lugs=[('no_such_lug', 90, 10)], plate='no_such_plate'),
]
flat = [penetration('pen_flat', 'Transverse flat bar', '2 2.5 0', 'Open', False, 180, 80, 20),
        penetration('pen_flat_mismatch', 'Asymmetric slot on flat bar', '2 3.5 0', 'Open', True, 180, 80, 20)]
pillar = [penetration('pen_pillar', 'Pillar through a deck', '1 3 1.5', 'Direct', False, 140, 140, 20)]

members = (longitudinal('st_t', 'T bar', 't1', -3, t_bar)
           + longitudinal('st_l', 'L bar', 'l1', -2, l_bar)
           + longitudinal('st_hp', 'Bulb flat', 'hp1', -1, bulb)
           + member('Stiffener', 'st_fb', 'Flat bar', 'flat1', '2 0 0', '2 5 0', '0 0 1', '1 0 0', flat))
pillar_xml = member('Pillar', 'pillar1', 'Pillar', 'tube1', '1 3 0', '1 3 3', '1 0 0', '0 1 0', pillar)

# the collar plates lie beside the web of their stiffener, seen from fore
plates = (plate('pl1', 'Web frame', -3.6, -0.4, 0, 0.6)
          + plate('lug1', 'Collar L bar', -2.03, -1.89, 0.01, 0.09)
          + plate('lug2', 'Collar bulb 1', -1.0, -0.88, 0.01, 0.10)
          + plate('lug3', 'Collar bulb 2', -1.06, -0.98, 0.01, 0.06))

panel = (f'<ocx:Panel id="panel1" name="Frame" ocx:GUIDRef="{guid("panel1")}" ocx:functionType="SHELL" '
         'ocx:tightness="NonTight">\n<ocx:UnboundedGeometry>\n'
         f'<ocx:Plane3D id="plane1" ocx:GUIDRef="{guid("plane1")}">\n'
         '<ocx:PointOnSurface coordinates="2.5 0 0" unit="Um" />\n<ocx:Normal direction="1 0 0" />\n'
         '</ocx:Plane3D>\n</ocx:UnboundedGeometry>\n<ocx:LimitedBy>\n<ocx:FreeEdgeCurve3D id="edge1">\n<ocx:CurveLength numericvalue="3.2" unit="Um" />\n'
         f'<ocx:Line3D id="edge1_line" ocx:GUIDRef="{guid("edge1line")}">\n<ocx:CurveLength numericvalue="3.2" unit="Um" />\n'
         '<ocx:StartPoint coordinates="2.5 -3.6 0.6" unit="Um" />\n<ocx:EndPoint coordinates="2.5 -0.4 0.6" unit="Um" />\n'
         '</ocx:Line3D>\n</ocx:FreeEdgeCurve3D>\n</ocx:LimitedBy>\n<ocx:ComposedOf>\n' + plates
         + f'{pillar_xml}</ocx:ComposedOf>\n</ocx:Panel>\n')


def section(ident, name, body):
    return (f'<ocx:BarSection id="{ident}" name="{name}" ocx:GUIDRef="{guid(ident)}">\n{body}\n'
            '</ocx:BarSection>\n')


def parametric(tag, **values):
    return f'<ocx:{tag}>\n' + '\n'.join(mm(k, v) for k, v in values.items()) + f'\n</ocx:{tag}>'


sections = (section('flat1', 'FB 150x12', parametric('FlatBar', Height=150, Width=12))
            + section('t1', 'T 120x80', parametric('TBar', Height=120, Width=80, WebThickness=8,
                                                   FlangeThickness=10))
            + section('l1', 'L 100x75', parametric('LBar', Height=100, Width=75, WebThickness=8,
                                                   FlangeThickness=10))
            + section('hp1', 'HP 140x8', '<ocx:BulbFlat>\n' + mm('Height', 140) + mm('WebThickness', 8)
                      + mm('Width', 27) + '<ocx:BulbAngle numericvalue="30" unit="UDeg" />'
                      + mm('BulbOuterRadius', 7) + '\n</ocx:BulbFlat>')
            + section('tube1', 'Tube 100x8', parametric('Tube', Diameter=100, Thickness=8)))

header = source[:source.index('<ocx:Stiffener ')]
header = re.sub(r'<ocx:Header [^>]*/>', '<ocx:Header name="penetrations_v330" author="OCX Viewer" '
                'organization="OCX Viewer" originating_system="hand written test data" application_version="1.0" '
                'time_stamp="2026-12-31T12:00:00+01:00" documentation="Test data" />', header)
header = re.sub(r'<ocx:Vessel id="vessel1" name="[^"]*"', '<ocx:Vessel id="vessel1" name="penetrations_v330"',
                header)
catalogue = ('<ocx:ClassCatalogue id="catalogue1">\n' + between('<ocx:MaterialCatalogue', '</ocx:MaterialCatalogue>')
             + '\n<ocx:XSectionCatalogue id="sections1" name="Sections">\n' + sections
             + '</ocx:XSectionCatalogue>\n</ocx:ClassCatalogue>\n')

open('data/Penetration/penetrations_v330.3docx', 'w', encoding='utf-8').write(
    header + panel + members + '  </ocx:Vessel>\n  ' + catalogue
    + between('<unitsml:UnitsML>', '</unitsml:UnitsML>') + '\n</ocx:ocxXML>\n')
