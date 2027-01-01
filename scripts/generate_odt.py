"""Create a right-to-left editable ODT from the report content. Export it with LibreOffice."""
from pathlib import Path
from html import unescape
from xml.sax.saxutils import escape, quoteattr
import re
import zipfile
import xml.etree.ElementTree as ET
from generate_report import pages, root

NS = {
    "office":"urn:oasis:names:tc:opendocument:xmlns:office:1.0",
    "style":"urn:oasis:names:tc:opendocument:xmlns:style:1.0",
    "text":"urn:oasis:names:tc:opendocument:xmlns:text:1.0",
    "fo":"urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0",
    "draw":"urn:oasis:names:tc:opendocument:xmlns:drawing:1.0",
    "svg":"urn:oasis:names:tc:opendocument:xmlns:svg-compatible:1.0",
    "xlink":"http://www.w3.org/1999/xlink",
    "table":"urn:oasis:names:tc:opendocument:xmlns:table:1.0",
}
ns = " ".join('xmlns:'+k+'="'+v+'"' for k,v in NS.items())
header = '<?xml version="1.0" encoding="UTF-8"?>'
styles = header + f'''<office:document-styles {ns} office:version="1.2">
<office:styles>
<style:default-style style:family="paragraph">
<style:paragraph-properties style:writing-mode="rl-tb"/>
<style:text-properties style:font-name="Arial" style:font-name-complex="Arial" fo:font-family="Arial" fo:font-size="13pt" style:font-size-complex="13pt" fo:language="fa" fo:country="IR"/>
</style:default-style>
<style:style style:name="CoverTitle" style:family="paragraph" style:master-page-name="First">
<style:paragraph-properties fo:text-align="center" fo:margin-top="7cm" fo:margin-bottom="1.1cm" style:writing-mode="rl-tb"/>
<style:text-properties fo:font-size="23pt" style:font-size-complex="23pt" fo:font-weight="bold" style:font-weight-complex="bold"/>
</style:style>
<style:style style:name="CoverBody" style:family="paragraph">
<style:paragraph-properties fo:text-align="center" fo:margin-top="0.4cm" fo:margin-bottom="0.4cm" style:writing-mode="rl-tb"/>
<style:text-properties fo:font-size="17pt" style:font-size-complex="17pt"/>
</style:style>
<style:style style:name="Body" style:family="paragraph">
<style:paragraph-properties fo:text-align="start" fo:margin-top="0.10cm" fo:margin-bottom="0.20cm" fo:line-height="140%" style:writing-mode="rl-tb"/>
</style:style>
<style:style style:name="Heading" style:family="paragraph" style:master-page-name="Standard">
<style:paragraph-properties fo:break-before="page" fo:margin-bottom="0.5cm" fo:border-bottom="1pt solid #333333" fo:padding-bottom="0.2cm" style:writing-mode="rl-tb"/>
<style:text-properties fo:font-size="21pt" style:font-size-complex="21pt" fo:font-weight="bold" style:font-weight-complex="bold"/>
</style:style>
<style:style style:name="Picture" style:family="paragraph">
<style:paragraph-properties fo:text-align="center" fo:margin-top="0.25cm" fo:margin-bottom="0.25cm"/>
</style:style>
<style:style style:name="Foot" style:family="paragraph">
<style:paragraph-properties fo:text-align="center" fo:margin-top="0.25cm" style:writing-mode="rl-tb"/>
<style:text-properties fo:font-size="10pt" style:font-size-complex="10pt"/>
</style:style>
<style:style style:name="Cell" style:family="table-cell">
<style:table-cell-properties fo:border="0.5pt solid #999999" fo:padding="0.1cm"/>
</style:style>
</office:styles>
<office:automatic-styles>
<style:page-layout style:name="A4"><style:page-layout-properties fo:page-width="21cm" fo:page-height="29.7cm" fo:margin="1.6cm" style:writing-mode="rl-tb"/></style:page-layout>
</office:automatic-styles>
<office:master-styles><style:master-page style:name="First" style:page-layout-name="A4" style:next-style-name="Standard"/><style:master-page style:name="Standard" style:page-layout-name="A4"><style:footer><text:p text:style-name="Foot">صفحه <text:page-number text:select-page="current">1</text:page-number></text:p></style:footer></style:master-page></office:master-styles>
</office:document-styles>'''
def plain(s):
    return escape(unescape(re.sub(r"<[^>]+>", "", s)))
def paragraph(s, style="Body"):
    return f'<text:p text:style-name="{style}">{plain(s)}</text:p>'
body = []
pictures = {}
for i,(title,content) in enumerate(pages,1):
    body.append(paragraph(title, "CoverTitle" if i == 1 else "Heading"))
    for token in re.findall(r"<p>.*?</p>|<figure>.*?</figure>|<table>.*?</table>|<div[^>]*>|</div>",content, re.S):
        if token.startswith("<p>"):
            body.append(paragraph(token, "CoverBody" if i == 1 else "Body"))
        elif token.startswith("<figure>"):
            name = re.search(r'src="diagrams/([^"]+)"', token).group(1)
            maxheight = float(re.search(r"max-height:([0-9]+)mm", token).group(1))/10
            data = (root/"docs/diagrams"/name).read_bytes()
            svg = ET.fromstring(data)
            view = [float(v) for v in svg.attrib["viewBox"].split()]
            ratio = view[2]/view[3]
            cap = 18.0 if name in ("service-class.svg", "facade-class.svg") else 13.5
            width = min(17.2, min(maxheight, cap)*ratio)
            height = width/ratio
            key = "Pictures/"+name
            pictures[key] = data
            body.append(f'<text:p text:style-name="Picture"><draw:frame draw:name="{name}" text:anchor-type="as-char" svg:width="{width:.3f}cm" svg:height="{height:.3f}cm"><draw:image xlink:href="{key}" xlink:type="simple" xlink:show="embed" xlink:actuate="onLoad"/></draw:frame></text:p>')
        elif token.startswith("<table>"):
            for row in re.findall(r"<tr>(.*?)</tr>", token, re.S):
                cells = re.findall(r"<t[hd]>(.*?)</t[hd]>", row, re.S)
                body.append(paragraph(" . ".join(cells)))

    number = str(i).translate(str.maketrans("0123456789","۰۱۲۳۴۵۶۷۸۹"))

content = header + f'<office:document-content {ns} office:version="1.2"><office:body><office:text>'+ "".join(body) + '</office:text></office:body></office:document-content>'
manifest = header + '<manifest:manifest xmlns:manifest="urn:oasis:names:tc:opendocument:xmlns:manifest:1.0" manifest:version="1.2"><manifest:file-entry manifest:full-path="/" manifest:media-type="application/vnd.oasis.opendocument.text"/>'
for name, mime in [("content.xml","text/xml"),("styles.xml","text/xml")] + [(k,"image/svg+xml") for k in pictures]:
    manifest += f'<manifest:file-entry manifest:full-path="{name}" manifest:media-type="{mime}"/>'
manifest += "</manifest:manifest>"
with zipfile.ZipFile(root/"docs/report.odt","w") as z:
    z.writestr("mimetype","application/vnd.oasis.opendocument.text",compress_type=zipfile.ZIP_STORED)
    for name,data in [("content.xml",content),("styles.xml",styles),("META-INF/manifest.xml",manifest),*pictures.items()]:
        z.writestr(name,data,compress_type=zipfile.ZIP_DEFLATED)
print("Editable report written.")
