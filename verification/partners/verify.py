"""Check observation records from one trial against its configured partner rules."""
import argparse
import json
import math
import re
from pathlib import Path

OBS = re.compile(r'ALCHEMY_OBSERVE (\S+) held=(\S+) count=(\d+) amplifier=(-?\d+) health=([\d.]+) shots=(\d+) applications=(\d+) clouds=(\d+)')
DAMAGE = re.compile(r'ALCHEMY_DAMAGE (scale[15]) (inFire|lava) loss=([\d.]+)')


def verify(profile, text):
    limited = profile in ('limiter', 'combined')
    scaling = profile in ('scaling', 'combined')
    observations = {}
    for key, held, count, amp, health, shots, hits, clouds in OBS.findall(text):
        assert key not in observations, 'duplicate trial ' + key
        observations[key] = dict(held=held, count=int(count), amplifier=int(amp), health=float(health),
                                 shots=int(shots), applications=int(hits), clouds=int(clouds))
    damage = {}
    for level, kind, raw in DAMAGE.findall(text):
        pct = 0.45 if kind == 'inFire' else 0.60
        expected = 10 / (1 + int(level[-1]) * pct / (3 * (1 - pct))) if scaling else 0
        assert math.isclose(float(raw), expected, abs_tol=0.001), (level,kind,raw,expected)
        damage[level+'_'+kind] = float(raw)
    if profile != 'legacy':
        assert len(damage)==4, damage
    def check(key, form, blocked=False, healing=False, level=1):
        row=observations[key]
        drink=form=='drinkable'
        expected_held=('minecraft:potion' if blocked else 'minecraft:glass_bottle') if drink else 'empty'
        assert (row['held'],row['count'])==(expected_held,int(drink)), (key,row)
        assert row['shots']==int(not drink) and row['clouds']==int(form=='lingering'), (key,row)
        if healing:
            if blocked:
                assert row['health']==4, (key,row)
            elif form=='lingering':
                assert row['health']>4, (key,row)
            else:
                expected=8 if profile=='legacy' else 12
                assert row['health']==expected, (key,row,expected)
        else:
            assert row['amplifier']==(-1 if blocked else level-1), (key,row)
            if blocked:
                assert row['applications']==0, (key,row)
            else:
                assert row['applications'] >= (2 if form=='lingering' else 1), (key,row)
    if profile!='legacy':
        for n in (1,5): check('scale'+str(n),'drinkable',level=n)
        check('cooldown_seed','drinkable')
        check('cooldown_drink','drinkable',limited)
        for form in ('drinkable','splash','lingering'):
            check('open_'+form,form)
            check('cap_seed_'+form,'drinkable')
            check('cap_'+form,form,limited)
    for form in ('drinkable','splash','lingering'):
        check('heal_seed_'+form,'drinkable',healing=True)
        check('heal_'+form,form,limited,healing=True)
    if limited:
        check('allowed_hud','drinkable')
        for form in ('splash','lingering'):
            check('mixed_seed_'+form,'drinkable')
            check('mixed_'+form,form,True)
            assert re.search(r'BUNDLE_END[^\n]*bundle=mixed_'+form+r' [^\n]*failed=0',text)
    return dict(profile=profile, damage=damage, observations=observations)


if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('profile',choices=['baseline','scaling','limiter','combined','legacy'])
    parser.add_argument('server_log',type=Path)
    args=parser.parse_args()
    print(json.dumps(verify(args.profile,args.server_log.read_text(encoding='utf-8')),indent=2))

