# Fills launcher/src/ui/index.template.html with the logo paths from launcher-parts.json -> index.html
import json, os
HERE = os.path.dirname(os.path.abspath(__file__)); UI = os.path.join(os.path.dirname(HERE), 'launcher', 'src', 'ui')
p = json.load(open(os.path.join(HERE, 'launcher-parts.json')))
s = open(os.path.join(UI, 'index.template.html')).read()
for k, v in {'VB': p['viewbox'], 'DEFS': p['defs'], 'SHARDS': p['shards'], 'CORE': p['core'], 'WORD_D': p['word_d'], 'WORD_VB': p['word_vb']}.items():
    s = s.replace('{{' + k + '}}', v)
open(os.path.join(UI, 'index.html'), 'w').write(s)
print('index.html written')
