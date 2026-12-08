#!/usr/bin/env python3
"""Builds the Marketplace images: one HTML page per feature, rendered to PNG by headless Chrome.
Diagrams are real d2 renders; the code is coloured the way the plugin colours it."""
import base64, html, os, re, subprocess, sys

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.dirname(HERE)
CHROME = '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'
KEYWORDS = {'vars', 'classes', 'layers', 'scenarios', 'steps', 'shape', 'style', 'fill', 'stroke', 'opacity', 'class',
            'direction', 'icon', 'label', 'near', 'link', 'tooltip', 'width', 'height', 'stroke-dash', 'stroke-width',
            'border-radius', 'shadow', 'font-color', 'font-size', 'grid-rows', 'grid-columns', 'multiple', 'bold',
            'source-arrowhead', 'target-arrowhead', 'd2-config', 'layout-engine', 'constraint', 'animated', 'theme-id'}
ARROW = re.compile(r'(<->|->|<-|--)')


def esc(text):
    return html.escape(text, quote=False)


def span(kind, text):
    return '<span class="%s">%s</span>' % (kind, esc(text)) if text else ''


def key_path(path, section):
    """A dotted key: keywords, and names coloured by what the enclosing section makes them."""
    out = []
    for i, part in enumerate(path.split('.')):
        if i:
            out.append(span('p', '.'))
        name = part.strip()
        pad_l, pad_r = part[:len(part) - len(part.lstrip())], part[len(part.rstrip()):]
        if name in KEYWORDS:
            kind = 'kw'
        elif name.startswith('(') or name.endswith(']') or name == '_' or name == '*' or name == '**':
            kind = 'p'
        else:
            kind = {'vars': 'var', 'classes': 'cls', 'boards': 'brd'}.get(section, 'shp')
            if i:  # below a class or variable name the rest is its own business
                kind = 'kw' if name in KEYWORDS else kind
        out.append(esc(pad_l) + own(kind, name) + esc(pad_r))
    return ''.join(out)


OWN = None  # when set: name -> colour index, the "own colour per name" look


def own(kind, name):
    if OWN is not None and kind in ('shp', 'cls', 'var') and name.lower() in OWN:
        return '<span class="%s o%d">%s</span>' % (kind, OWN[name.lower()], esc(name))
    return span(kind, name)


def value(text, after_class=False):
    out, pos = [], 0
    for m in re.finditer(r'\$\{([^}]*)\}', text):
        out.append(span('cls' if after_class else 'str', text[pos:m.start()]))
        name = m.group(1)
        if OWN is not None and name.lower() in OWN:
            out.append('<span class="var o%d">%s</span>' % (OWN[name.lower()], esc(m.group(0))))
        else:
            out.append(span('var', m.group(0)))
        pos = m.end()
    rest = text[pos:]
    if after_class and rest.strip():
        lead = rest[:len(rest) - len(rest.lstrip())]
        out.append(esc(lead) + own('cls', rest.strip()))
    elif re.fullmatch(r'\s*-?\d+(\.\d+)?\s*', rest):
        out.append(span('num', rest))
    elif rest.strip() in ('true', 'false', 'null'):
        out.append(span('kw', rest))
    else:
        out.append(span('str', rest))
    return ''.join(out)


def statement(text, section):
    """One statement without braces: `a.b -> c: label`, `key: value`, or a bare key."""
    if not text.strip():
        return esc(text)
    m = re.match(r'^((?:"[^"]*"|[^:"])*?):(.*)$', text)
    head, tail = (m.group(1), m.group(2)) if m else (text, None)
    parts = ARROW.split(head)
    out = []
    for i, part in enumerate(parts):
        out.append(span('arrow', part) if i % 2 else key_path(part, section))
    if tail is not None:
        last = head.split('.')[-1].strip()
        out.append(span('p', ':') + value(tail, after_class=(last == 'class')))
    return ''.join(out)


def colour(code, marks=None):
    """D2 source to HTML lines. marks: {line number: css class} for a highlighted or struck line."""
    lines, stack, block = [], [], None
    for n, raw in enumerate(code.split('\n'), 1):
        line = raw
        if block is not None:  # inside |md ... |
            if line.strip() == '|':
                block = None
                body = span('p', line)
            else:
                body = markdown(line)
        elif line.strip().startswith('#'):
            body = span('com', line)
        elif line.strip().startswith('...@') or line.strip().startswith('@'):
            body = span('imp', line)
        else:
            section = None
            for name in stack:
                if name in ('vars', 'classes'):
                    section = name
                    break
            if stack and stack[-1] in ('layers', 'scenarios', 'steps'):
                section = 'boards'
            body, rest = '', line
            while rest:
                m = re.search(r'[{};]', rest)
                if not m:
                    opener = re.match(r'^(.*?:\s*)(\|\w*)\s*$', rest)
                    if opener:
                        body += statement(opener.group(1).rstrip().rstrip(':'), section) + span('p', ':') + ' ' + span('p', opener.group(2))
                        block = opener.group(2)
                    else:
                        body += statement(rest, section)
                    break
                chunk, ch = rest[:m.start()], m.group(0)
                body += statement(chunk, section) if chunk.strip() else esc(chunk)
                body += span('p', ch)
                if ch == '{':
                    name = re.split(r'[:.]', chunk.strip().rstrip(':').strip())[0].strip() if chunk.strip() else ''
                    first = chunk.strip().rstrip(':').strip().split('.')[0].split(':')[0].strip()
                    stack.append(first)
                    if first in ('vars', 'classes'):
                        section = first
                    elif first in ('layers', 'scenarios', 'steps'):
                        section = 'boards'
                    else:
                        section = section if section in ('vars', 'classes') else None
                elif ch == '}':
                    if stack:
                        stack.pop()
                    section = next((s for s in stack if s in ('vars', 'classes')), None)
                rest = rest[m.end():]
        cls = (marks or {}).get(n, '')
        lines.append('<div class="ln %s"><i>%d</i><code>%s</code></div>' % (cls, n, body or '&nbsp;'))
    return '\n'.join(lines)


def markdown(line):
    text = esc(line)
    if line.strip().startswith('#'):
        return '<span class="mdh">%s</span>' % text
    text = re.sub(r'\*\*(.+?)\*\*', r'<span class="mdb">**\1**</span>', text)
    text = re.sub(r'`(.+?)`', r'<span class="mdc">`\1`</span>', text)
    return '<span class="md">%s</span>' % text


def render(name, code, layout='elk', theme='200', pad='24'):
    """Renders D2 with the real d2 and returns the SVG text."""
    src = os.path.join(HERE, 'd2', name + '.d2')
    out = os.path.join(HERE, 'd2', name + '.svg')
    os.makedirs(os.path.dirname(src), exist_ok=True)
    open(src, 'w').write(code)
    done = subprocess.run(['d2', '--layout=' + layout, '--theme=' + theme, '--pad=' + pad, '--bundle=false', src, out],
                          capture_output=True, text=True)
    if done.returncode:
        sys.exit('d2 failed for %s: %s' % (name, done.stderr))
    svg = open(out).read()
    return svg[svg.index('<svg'):]


def page(name, title, subtitle, body):
    css = open(os.path.join(HERE, 'style.css')).read()
    js = open(os.path.join(HERE, 'mark.js')).read()
    doc = ('<!DOCTYPE html><html><head><meta charset="utf-8"><style>%s</style></head><body>'
           '<header><div class="brand"><b>D2 Studio</b><span>for JetBrains IDEs</span></div>'
           '<h1>%s</h1><p>%s</p></header><main>%s</main><script>%s</script></body></html>'
           % (css, title, subtitle, body, js))
    path = os.path.join(HERE, name + '.html')
    open(path, 'w').write(doc)
    png = os.path.join(OUT, name + '.png')
    subprocess.run([CHROME, '--headless=new', '--disable-gpu', '--hide-scrollbars', '--force-device-scale-factor=2',
                    '--window-size=1280,800', '--virtual-time-budget=2000', '--screenshot=' + png, 'file://' + path],
                   capture_output=True)
    print(png)


def editor(code, tab='diagram.d2', marks=None, extra='', cls=''):
    return ('<section class="card editor %s"><div class="tab"><em></em>%s</div><div class="code">%s%s</div></section>'
            % (cls, tab, colour(code, marks), extra))


def preview(svg, mark=None, toolbar='', cls=''):
    attr = ' data-mark="%s"' % base64.b64encode(mark.encode()).decode() if mark else ''
    return ('<section class="card preview %s"><div class="tab"><em class="eye"></em>Preview%s</div>'
            '<div class="stage"%s>%s</div></section>' % (cls, toolbar, attr, svg))


exec(open(os.path.join(HERE, 'pages.py')).read())
