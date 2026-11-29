# Rebuilds src/main/resources/creatorium_emotes/default_emoji.tsv.
# Inputs: the discord-emoji npm package (esm/mod.js) unpacked to /tmp/emo/dl/discord-emoji, and the
# jsDelivr file list of jdecked/twemoji@<version> saved as /tmp/emo/dl/tw.json (data.jsdelivr.com/v1/packages/gh/jdecked/twemoji@<version>?structure=flat).
# Run: python3 -I tools/build_default_emoji_table.py src/main/resources/creatorium_emotes/default_emoji.tsv
# If the Twemoji version changes, update Emote.TWEMOJI_BASE to match.
import json,re,sys,collections
src=open('/tmp/emo/dl/discord-emoji/package/esm/mod.js',encoding='utf-8').read()
tw={x['name'].split('/')[-1][:-4] for x in json.load(open('/tmp/emo/dl/tw.json'))['files'] if x['name'].startswith('/assets/72x72/')}
pairs=re.findall(r'^\s*"([^"]+)":\s*"((?:[^"\\]|\\.)*)",?\s*$',src,re.M)
def fname(e):
    cps=[f'{ord(c):x}' for c in e]
    if '200d' not in cps: cps=[c for c in cps if c!='fe0f']
    return '-'.join(cps)
by_emoji=collections.OrderedDict(); missing=set()
for name,emo in pairs:
    emo=json.loads('"'+emo+'"')
    f=fname(emo)
    if f not in tw:
        f2='-'.join(f'{ord(c):x}' for c in emo)          # some files keep fe0f
        f3='-'.join(c for c in f2.split('-') if c!='fe0f')
        f = f2 if f2 in tw else (f3 if f3 in tw else None)
    if not f: missing.add((name,emo)); continue
    by_emoji.setdefault(emo,[f,[]])[1].append(name)
names=[n for _,(f,ns) in by_emoji.items() for n in ns]
print('shortcodes',len(pairs),'unique emoji',len(by_emoji),'kept shortcodes',len(names),'missing image',len(missing), file=sys.stderr)
print('dup names',[n for n,c in collections.Counter(names).items() if c>1][:5], file=sys.stderr)
print('missing sample',sorted(missing)[:8], file=sys.stderr)
for k in ['smile','thumbsup','+1','heart','flag_us','thumbsup_tone3','man_technologist_tone2','regional_indicator_a','skull','joy','100']:
    hit=[(e,f) for e,(f,ns) in by_emoji.items() if k in ns]; print(' ',k,hit[:1], file=sys.stderr)
out=open(sys.argv[1],'w',encoding='utf-8')
out.write('# Discord default emojis: emoji<TAB>twemoji file<TAB>shortcodes. From discord-emoji 2.5.3 (MIT) and Twemoji 17.0.3 (graphics CC-BY 4.0).\n')
for e,(f,ns) in by_emoji.items(): out.write(f'{e}\t{f}\t{",".join(ns)}\n')
