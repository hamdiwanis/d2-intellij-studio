# One page per feature. Executed by build.py.

SHOP = '''vars: {
  region: eu-west-1
}
classes: {
  service: {style.border-radius: 8}
  store: {shape: cylinder}
}

users: Users {shape: person}
gateway: API Gateway {class: service}
orders: Orders {class: service}
db: Orders DB (${region}) {class: store}
events: Events {shape: queue}

users -> gateway: HTTPS
gateway -> orders: REST
orders -> db: SQL
orders -> events: publish'''


def mark_text(html_lines, line, text, cls, nth=1):
    """Wraps the nth occurrence of text on a line of coloured code in a span of class cls."""
    rows = html_lines.split('\n')
    row, needle, start = rows[line - 1], esc(text), 0
    for _ in range(nth):
        at = row.index(needle, start + 1 if start else row.index('<code>'))
        start = at
    rows[line - 1] = row[:start] + '<span class="%s">%s</span>' % (cls, needle) + row[start + len(needle):]
    return '\n'.join(rows)


def editor_html(code_html, tab='diagram.d2', extra='', cls='', note=''):
    note = '<span class="note">%s</span>' % note if note else ''
    return ('<section class="card editor %s"><div class="tab"><em></em>%s%s</div><div class="code">%s%s</div></section>'
            % (cls, tab, note, code_html, extra))


# 0. Everything at a glance: one card per feature, each with a small picture of it
def mini(code, marks=None, cls=''):
    return '<div class="mini %s">%s</div>' % (cls, colour(code, marks))


def pic(svg, mark=None):
    attr = ' data-mark="%s"' % base64.b64encode(mark.encode()).decode() if mark else ''
    return '<div class="pic stage2"%s>%s</div>' % (attr, svg)


def fcard(art, title, text):
    return '<div class="fcard"><div class="art">%s</div><div class="cap"><b>%s</b><span>%s</span></div></div>' % (art, title, text)


TINY = 'direction: right\nusers -> api -> db\nusers.shape: person\napi: API\ndb.shape: cylinder'
tiny_svg = render('tiny', TINY, pad='10')

c1 = fcard(mini('users -> api -> db\nusers.shape: person\ndb.shape: cylinder', cls='half') + pic(tiny_svg),
           'Live preview', 'Redraws as you type. Zoom, pan, pinch, export.')

c2 = fcard(mini('users -> api -> db\napi: API\ndb.shape: cylinder', marks={2: 'caret'}, cls='half')
           + pic(tiny_svg, mark='api'),
           'Click a shape, land on its code', 'The shape at the caret is framed. Board switcher for layers.')

h = colour('api: API {\n  class: servce\n  style.opacity: 1.6\n}')
h = mark_text(h, 2, 'servce', 'err')
h = mark_text(h, 3, '1.6', 'warn')
c3 = fcard('<div class="mini">%s</div>' % h
           + '<div class="popup" style="right:12px;bottom:10px"><div class="head w">\'opacity\' must be between 0 and 1</div>'
             '<div class="row on"><span class="ico fix"></span><b>Set to 1</b><small>Alt+Enter</small></div></div>',
           'Errors and quick fixes', 'From the d2 compiler, plus inspections of its own.')

c4 = fcard(mini('db: DB {\n  shape: \n}', marks={2: 'caret'})
           + '<div class="popup" style="left:84px;top:50px;min-width:190px">'
             '<div class="row on"><span class="ico k"></span><b>cylinder</b><small>shape</small></div>'
             '<div class="row"><span class="ico k"></span>queue<small>shape</small></div>'
             '<div class="row"><span class="ico k"></span>hexagon<small>shape</small></div></div>',
           'Completion', 'Keywords, shapes, classes, variables, import paths.')

a5 = mark_text(colour('classes: {\n  service: {...}\n}'), 2, 'service', 'sel')
b5 = colour('...@common\napi: API {class: service}\njobs: Jobs {class: service}')
b5 = mark_text(b5, 2, 'service', 'use')
b5 = mark_text(b5, 3, 'service', 'use')
c5 = fcard('<div class="mini" style="flex:.8"><span class="filechip">common.d2</span>%s</div><div class="to">&#8644;</div>'
           '<div class="mini" style="flex:1.25"><span class="filechip">diagram.d2</span>%s</div>' % (a5, b5),
           'Navigate and rename, across files', 'Shapes, classes, variables and boards follow @imports.')

c6 = fcard(mini('api.style.fill: red\napi.style.stroke: blue\n\na -> b -> c') + '<div class="to">&rarr;</div>'
           + mini('api.style: {\n  fill: red\n  stroke: blue\n}\na -> b\nb -> c'),
           'Alt-Enter intentions', 'Nest or flatten keys, split chains, extract variables and classes.')

OWN = {'users': 0, 'api': 2, 'db': 3, 'svc': 5, 'region': 6}
own5 = mini('vars: {region: eu}\nclasses: {svc: {}}\napi: API {class: svc}\ndb: DB (${region})\nusers -> api -> db')
OWN = None
c7 = fcard(mini('vars: {region: eu}\nclasses: {svc: {}}\napi: API {class: svc}\ndb: DB (${region})\nusers -> api -> db') + own5,
           'Names coloured by what they are', 'By type, or a colour of its own for every name.')

c8 = fcard(mini('notes: |md\n  # Orders service\n  Uses **Orders DB**\n  and the `outbox`.\n|', cls='half')
           + pic(render('tinymd', 'notes: |md\n  # Orders service\n  Uses **Orders DB**\n  and the `outbox`.\n|', pad='8')),
           'Markdown, LaTeX and code inside', 'Block strings are highlighted as their own language.')

h9 = colour('api -> db: ${region}\nvars: {region: eu-west-1}\ndb.shape: cylinder').split('\n')
h9[0] = h9[0].replace('</code>', '<span class="hint">= eu-west-1</span></code>')
c9 = fcard('<div class="mini">%s</div>' % '\n'.join(h9)
           + '<div class="popup" style="right:12px;bottom:8px;min-width:150px"><div class="head" style="color:#a4a8b1">New | D2 Diagram</div>'
             '<div class="row on"><span class="ico f"></span><b>Flowchart</b></div><div class="row"><span class="ico f"></span>Sequence diagram</div>'
             '</div>',
           'Hints, docs and templates', 'Variable values inline, Quick Documentation, d2 fmt.')

page('00-overview', 'Everything you need to write D2 diagrams, inside your IDE',
     'A live preview and a full editor for the D2 diagram language: it checks, completes, navigates and refactors your diagrams as you write.',
     '<div class="cards">' + c1 + c2 + c3 + c4 + c5 + c6 + c7 + c8 + c9 + '</div>')

# 1. Live preview
page('01-live-preview', 'A live preview beside your D2 code',
     'The diagram redraws in the background as you type. Zoom, pan with the trackpad, fit, and export to SVG, PNG or PDF.',
     editor(SHOP) + preview(render('shop', SHOP), cls='wide'))

# 2. Preview and text together
BOARDS = '''direction: right
users: Users {shape: person}
gateway: API Gateway
orders: Orders
db: Orders DB {shape: cylinder}

users -> gateway -> orders -> db

layers: {
  orders: {
    api: REST API
    worker: Worker
    outbox: Outbox {shape: queue}
    api -> worker -> outbox
  }
}'''
chips = '<span class="chips"><span class="chip on">root</span><span class="chip">layers.orders</span></span>'
page('02-click-to-source', 'Click a shape, land on its code',
     'Click anything in the preview to jump to where it is written. The shape under the caret is framed, and a board switcher follows you into layers, scenarios and steps.',
     editor(BOARDS, marks={4: 'caret'}) + preview(render('boards', BOARDS.split('\nlayers')[0]), mark='orders', toolbar=chips, cls='wide')
     + '<div class="label" style="left:560px;top:118px">caret on <b>orders</b> &rarr; framed in the preview</div>')

# 3. Errors and inspections
BROKEN = '''classes: {
  service: {style.border-radius: 8}
  legacy: {style.opacity: 0.4}
}
gateway: API Gateway {
  class: servce
  style.opacity: 1.6
  style.fill: #1d3a5f
}
orders: Orders {shape: cilinder}
gateway -> orders'''
h = colour(BROKEN)
h = mark_text(h, 6, 'servce', 'err')
h = mark_text(h, 7, '1.6', 'warn')
h = mark_text(h, 8, '#1d3a5f', 'warn')
h = mark_text(h, 10, 'cilinder', 'err')
h = mark_text(h, 3, 'legacy', 'weak')
popup = ('<div class="popup" style="left:370px;top:130px"><div class="head w">\'opacity\' must be between 0 and 1</div>'
         '<div class="row on"><span class="ico fix"></span><b>Set to 1</b><small>Alt+Enter</small></div></div>'
         '<div class="popup" style="left:215px;top:300px;max-width:520px"><div class="head">\'#1d3a5f\' is read as a comment, so the key has no value. Quote it to use it as a colour</div>'
         '<div class="row on"><span class="ico fix"></span><b>Wrap in quotes: "#1d3a5f"</b><small>Alt+Enter</small></div></div>')
side = ('<section class="card narrow"><div class="tab"><em class="eye"></em>What gets checked</div><div class="popup" style="position:static;border:0;border-radius:0;box-shadow:none;background:none;flex:1">'
        '<div class="doc" style="max-width:none;font-size:14.5px;line-height:1.75">'
        '<b>From the d2 compiler</b><br>Errors and warnings, underlined where they are, straight from <code>d2</code> itself.<br><br>'
        '<b>Inspections with quick fixes</b><br>Unknown shapes and values &middot; undefined classes &middot; style numbers out of range &middot; '
        'hex colours without quotes &middot; deprecated names &middot; properties set twice &middot; unused classes and variables &middot; missing imports'
        '</div></div></section>')
page('03-errors-and-fixes', 'Mistakes underlined, with a fix one keystroke away',
     'Errors come from the d2 compiler itself. Inspections catch what the compiler lets through, and most of them offer a quick fix.',
     editor_html(h, extra=popup, cls='wide') + side)

# 4. Completion
COMPLETE = '''classes: {
  service: {style.border-radius: 8}
  store: {shape: cylinder}
}
users: Users {shape: person}
gateway: API Gateway {class: service}
orders: Orders {
  class: service
  shape: 
}
gateway -> orders'''
h = colour(COMPLETE, marks={9: 'caret'})
popup = ('<div class="popup" style="left:150px;top:228px;min-width:330px">'
         '<div class="row on"><span class="ico k"></span><b>cylinder</b><small>shape</small></div>'
         '<div class="row"><span class="ico k"></span>queue<small>shape</small></div>'
         '<div class="row"><span class="ico k"></span>hexagon<small>shape</small></div>'
         '<div class="row"><span class="ico k"></span>person<small>shape</small></div>'
         '<div class="row"><span class="ico k"></span>sql_table<small>shape</small></div>'
         '<div class="row"><span class="ico k"></span>sequence_diagram<small>shape</small></div></div>'
         '<div class="popup" style="left:500px;top:228px"><div class="doc"><b>cylinder</b><br>A database or other store. '
         'Set with <code>shape: cylinder</code>.</div></div>')
side = ('<section class="card narrow"><div class="tab"><em class="eye"></em>Completes</div><div class="popup" style="position:static;border:0;border-radius:0;box-shadow:none;background:none;flex:1">'
        '<div class="doc" style="max-width:none;font-size:14.5px;line-height:1.9">'
        'Keywords and style properties<br>Shape names and other fixed values<br>Class names after <code>class:</code><br>'
        'Variables inside <code>${ }</code><br>File paths after <code>@</code><br>Shapes already declared<br><br>'
        '<b>Quick Documentation</b><br>What a keyword does, the values it takes, and a link to the D2 docs.'
        '</div></div></section>')
page('04-completion', 'Completion that knows D2',
     'Keywords, shapes, style values, your own classes and variables, import paths, and the shapes already in the diagram.',
     editor_html(h, extra=popup, cls='wide') + side)

# 5. Navigation, rename, imports
COMMON = '''vars: {
  region: eu-west-1
}
classes: {
  service: {style.border-radius: 8}
  store: {shape: cylinder}
}'''
USES = '''...@common

gateway: API Gateway {class: service}
orders: Orders {class: service}
db: Orders DB (${region}) {class: store}

gateway -> orders -> db'''
a = mark_text(colour(COMMON), 5, 'service', 'sel')
b = colour(USES)
b = mark_text(b, 3, 'service', 'use')
b = mark_text(b, 4, 'service', 'use')
page('05-navigate-and-rename', 'Go to declaration, find usages and rename, across files',
     'Shapes, classes, variables and boards are followed through <code style="color:#6aab73">@imports</code>. Rename a class once and every diagram that uses it follows.',
     editor_html(a, tab='common.d2', note='declared here', cls='narrow')
     + '<div class="arrowmid">&#8644;</div>'
     + editor_html(b, tab='diagram.d2', note='2 usages')
     + '<div class="label" style="left:64px;top:196px">Rename &rarr; updates both files</div>'
     + '<div class="label grey" style="left:636px;top:232px">Cmd-click &rarr; opens common.d2</div>')

# 6. Intentions
BEFORE = '''gateway.style.fill: "#1d3a5f"
gateway.style.stroke: "#4a9eff"

users -> gateway -> orders -> db'''
AFTER = '''gateway: {
  style: {
    fill: "#1d3a5f"
    stroke: "#4a9eff"
  }
}

users -> gateway
gateway -> orders
orders -> db'''
menu = ('<div class="popup" style="left:120px;top:116px;min-width:320px">'
        '<div class="row on"><span class="ico fix"></span><b>Convert to nested map</b></div>'
        '<div class="row"><span class="ico fix"></span>Split into separate connections</div>'
        '<div class="row"><span class="ico fix"></span>Flip arrow direction</div>'
        '<div class="row"><span class="ico fix"></span>Extract value to a variable</div>'
        '<div class="row"><span class="ico fix"></span>Extract style to a class</div>'
        '<div class="row"><span class="ico fix"></span>Delete \'gateway\' and its connections</div></div>')
page('06-intentions', 'Alt-Enter refactorings for diagrams',
     'Convert dotted keys to nested maps and back, split a chain, flip an arrow, extract a value to a variable or a style to a class, merge duplicate declarations.',
     editor_html(colour(BEFORE), tab='before', extra=menu)
     + '<div class="arrowmid">&rarr;</div>'
     + editor_html(colour(AFTER), tab='after'))

# 7. Colours
legend = '<div class="legend"><span style="color:#c77dbb">shape</span><span style="color:#56a8f5">class</span><span style="color:#e0b46a">variable</span><span style="color:#cf8e6d">keyword</span></div>'
by_type = editor_html(colour(SHOP), tab='Colour by type (default)') .replace('</div></section>', '</div>' + legend + '</section>')
OWN = {'users': 0, 'gateway': 1, 'orders': 2, 'db': 3, 'events': 4, 'service': 7, 'store': 8, 'region': 5}
own_html = editor_html(colour(SHOP), tab='A colour of its own for every name (optional)')
OWN = None
page('07-colours', 'Names coloured by what they are',
     'Shapes, classes, variables and boards are told apart at a glance. Turn on the option and every name keeps one colour wherever it is written.',
     by_type + own_html)

# 8. Block strings, hints, templates
NOTES = '''vars: {
  region: eu-west-1
}
orders: Orders {shape: hexagon}
db: Orders DB {shape: cylinder}
orders -> db: ${region}

notes: |md
  # Orders service
  Writes to **Orders DB** and publishes
  an event through the `outbox`.
|'''
h = colour(NOTES)
h = h.split('\n')
h[5] = h[5].replace('</code>', '<span class="hint">= eu-west-1</span></code>')
h = '\n'.join(h)
gutter = ('<svg class="gut" style="top:%dpx" viewBox="0 0 14 14"><polygon points="3.5,1.5 10.5,1.5 13,7 10.5,12.5 3.5,12.5 1,7" fill="none" stroke="#9aa0aa" stroke-width="1.3"/></svg>' % (14 + 3 * 23.5 + 4)
          + '<svg class="gut" style="top:%dpx" viewBox="0 0 14 14"><path d="M2 3.5c0-1.1 2.2-2 5-2s5 .9 5 2v7c0 1.1-2.2 2-5 2s-5-.9-5-2z M2 3.5c0 1.1 2.2 2 5 2s5-.9 5-2" fill="none" stroke="#9aa0aa" stroke-width="1.3"/></svg>' % (14 + 4 * 23.5 + 4))
templates = ('<div class="popup" style="right:22px;bottom:22px;min-width:230px">'
             '<div class="head" style="color:#a4a8b1">New | D2 Diagram</div>'
             '<div class="row on"><span class="ico f"></span><b>Empty diagram</b></div><div class="row"><span class="ico f"></span>Flowchart</div>'
             '<div class="row"><span class="ico f"></span>Sequence diagram</div><div class="row"><span class="ico f"></span>Tables (ERD)</div>'
             '<div class="row"><span class="ico f"></span>Grid</div><div class="row"><span class="ico f"></span>Layers</div></div>')
page('08-blocks-hints-templates', 'Markdown inside, hints alongside',
     'Text in <code style="color:#6aab73">|md</code>, <code style="color:#6aab73">|latex</code> and code blocks is highlighted and completed as its own language. Variable values show as hints, shape types in the gutter, and new diagrams start from a template.',
     editor_html(h, extra=gutter) + preview(render('notes', NOTES)) + templates)
