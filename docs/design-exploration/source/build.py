# Rebuilds ../wildlife-album-matur.html from the files in this folder.
import re,json,os
os.chdir(os.path.dirname(os.path.abspath(__file__)))
r=lambda f:open(f,encoding='utf8').read()
gl='';GV={}
for g in 'birds mammals reptiles amphibians fish'.split():
  s=r(f'../../../app/src/main/assets/taxon-glyphs/{g}.svg');GV[g]=re.sub(r'\.0+','',re.search(r'viewBox="([^"]+)"',s)[1])
  tr=re.search(r'<g transform="([^"]+)"',s)[1];gl+=f'<g id="g-{g}"><g transform="{tr}">'+''.join(f'<path d="{" ".join(d.split())}"/>' for d in re.findall(r'<path d="([^"]+)"',s))+'</g></g>'
F=lambda i,b:f'<filter id="f-{i}" x="0" y="0" width="1" height="1" color-interpolation-filters="sRGB">{b}</filter>'
fl=''.join(F(k,f'<feFlood flood-color="{c}"/><feComposite in2="SourceAlpha" operator="in"/>')+F(k+'a',f'<feMorphology in="SourceAlpha" operator="erode" radius="1.300" result="e"/><feComposite in="SourceAlpha" in2="e" operator="out" result="o"/><feFlood flood-color="{c}" result="c"/><feComposite in="c" in2="o" operator="in" result="ring"/><feFlood flood-color="{c}" flood-opacity=".26"/><feComposite in2="SourceAlpha" operator="in" result="t"/><feMerge><feMergeNode in="t"/><feMergeNode in="ring"/></feMerge>') for k,c in {'l':'#3a1838','d':'#d99a6a'}.items())+F('beast','<feFlood flood-color="#2a1029"/><feComposite in2="SourceAlpha" operator="in"/>')
hero=r('hero.json') if os.path.exists('hero.json') else '{}'
html=f'''<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Wildlife, Àlbum madur</title>
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin><link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Sofia+Sans+Extra+Condensed:ital,wght@0,600..900;1,600..900&family=Sofia+Sans:ital,wght@0,400..800;1,400..800&display=swap">
<style>{r('shell2.css')}{r('ui.css')}{r('ui3.css')}{r('ui4.css')}</style></head><body>
<svg width="0" height="0" style="position:absolute" aria-hidden="true"><defs>{gl}{fl}</defs></svg>
<header class="wrap"><h1>Àlbum, grown up</h1><p>Third design iteration, built from Àlbum, now one notch calmer. Species, names, shapes and progress rules are the app’s real data. The trips, dates, notes and nearby counts are invented. Ordinary iNaturalist photos by other people stand in for yours.</p></header>
<div class="bar1"><div class="wrap"><div class="tabs" role="tablist"></div><div class="set"></div></div></div>
<main class="wrap" id="view"></main><footer class="wrap"><details><summary>Photo and silhouette credits</summary><div id="cred"></div></details><p>Map outlines from Natural Earth. Photos, silhouettes and fonts load from the internet.</p></footer>
<script>const GV={json.dumps(GV)},HERO={hero};const D={r('d.json').replace('</','<\\/')};
{r('art.js')}
{r('model.js')}
{r('near.js')}
{r('ui.js')}
{r('ui2.js')}
{r('ui3.js')}
{r('ui4.js')}
{r('shell2.js')}</script></body></html>'''
open('../wildlife-album-matur.html','w',encoding='utf8').write(html);print(len(html))
