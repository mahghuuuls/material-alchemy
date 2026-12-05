from pathlib import Path
from collections import Counter
from io import BytesIO
from copy import deepcopy
import zlib, sys
import fixtures as f
n=f.n
case=sys.argv[1]
root=f.here
world=Path('workspace/runtime')/case/'server/runtime-test'

def read_region(path,cx=0,cz=0):
    if not path.exists(): return None
    with path.open('rb') as data:
        data.seek(4*((cx%32)+(cz%32)*32))
        sector=int.from_bytes(data.read(3),'big')
        if not sector: return None
        data.seek(4096*sector)
        size=int.from_bytes(data.read(4),'big')
        assert data.read(1)==b'\x02'
        return n.File.parse(BytesIO(zlib.decompress(data.read(size-1))))['Level']

def stacks(t):
    return [(int(e['Slot']), str(e['id']),int(e['Count']),int(e['Damage']),e.get('tag')) for e in t['Items']]

before=read_region(root/(case+'-before.mca'))
initial=f.at(before,0,4,0)
assert int(initial['Fuel'])>0 and int(initial['BrewTime'])>0
assert 'MaterialAlchemyVersion' not in initial
assert before['TileEntities'][0]['id']=='minecraft:hopper'
assert int(before['TileEntities'][0]['TransferCooldown'])==0
for phase in ('after','reload'):
    post=read_region(root/(case+'-'+phase+'.mca'))
    for x in [0,4]:
        t=f.at(post,x,4,0)
        assert t['MaterialAlchemyVersion']==2 and t['Fuel']==0 and t['BrewTime']==0, (phase,x,t)
        old=f.at(before,x,4,0)
        assert t['id']==old['id'] and stacks(t)==stacks(old), (phase,x,t)
    assert not f.at(post,0,3,0)['Items'],phase
    for x in [8,12]:
        assert f.at(before,x,4,0)==f.at(post,x,4,0),(phase,x)
    print(phase,'stock and tags match; hopper empty; charges and timer zero; invalid records intact')
drops=[]
for cx in [-1,0,1]:
    for cz in [-1,0,1]:
        level=read_region(world/'region'/f'r.{cx//32}.{cz//32}.mca',cx,cz)
        if level is None: continue
        for e in level['Entities']:
            if e['id']=='minecraft:item': drops.append(e['Item'])
def amounts(items):
    counts=Counter()
    for t in items:
        counts[(str(t['id']),int(t.get('Damage',0)),str(t.get('tag','')))]+=int(t['Count'])
    return counts
expect=amounts(initial['Items'])
expect['minecraft:brewing_stand',0,'']+=3
assert amounts(drops)==expect, (amounts(drops),expect)
remaining=read_region(root/(case+'-destroy.mca'))
assert not f.at(remaining,0,3,0)['Items']
assert {int(t['x']) for t in remaining['TileEntities'] if int(t['y'])==4}=={4}
records=[n.load(p)['data'] for p in (world/'data').glob('materialalchemy_recovered_stand_*.dat')]
assert len(records)==2
for record in records:
    assert record==f.at(before,int(record['x']),4,0),record
print('break: exact tagged potion, 9 sugar, 6 physical powder, 3 stand drops; 2 exact recovery records')
