"""Inspect stopped, disposable server saves. Always append replacement chunk payloads."""
from pathlib import Path
from io import BytesIO
from copy import deepcopy
import json
import sys
import zlib

here = Path(__file__).resolve().parent
sys.path.insert(0, str(here / "python"))
import nbtlib as n

def chunk(world):
    path = Path(world) / 'region/r.0.0.mca'
    with path.open('rb') as f:
        sector = int.from_bytes(f.read(3), 'big')
        assert sector
        f.seek(sector * 4096)
        size = int.from_bytes(f.read(4), 'big')
        assert f.read(1) == b'\x02'
        return n.File.parse(BytesIO(zlib.decompress(f.read(size - 1))))

def write(world, root):
    path = Path(world) / 'region/r.0.0.mca'
    buf = BytesIO()
    root.write(buf)
    payload = b'\x02' + zlib.compress(buf.getvalue())
    record = len(payload).to_bytes(4,'big') + payload
    sectors = (len(record)+4095)//4096
    with path.open('r+b') as f:
        f.seek(0,2)
        assert f.tell()%4096==0
        start = f.tell()//4096
        f.write(record.ljust(sectors*4096,b'\x00'))
        f.seek(0)
        f.write(start.to_bytes(3,'big')+bytes([sectors]))

def block(level,x,y,z,id):
    sec=next(s for s in level['Sections'] if s['Y']==y//16)
    idx=((y%16)*16+z)*16+x
    sec['Blocks']=sec['Blocks'].copy()
    sec['Data']=sec['Data'].copy()
    sec['Blocks'][idx]=id if id<128 else id-256
    old=int(sec['Data'][idx//2])&255
    val=old & (15 if idx%2 else 240)
    sec['Data'][idx//2]=val if val<128 else val-256

def at(level,x,y,z):
    return next(t for t in level['TileEntities'] if tuple(map(int,(t['x'],t['y'],t['z'])))==(x,y,z))

def inspect(level):
    for t in level['TileEntities']:
        print(t.snbt())
    for e in level['Entities']:
        if 'Item' in e: print('drop',e['Item'].snbt(),e['Pos'].snbt())

def setup(world,kind):
    root=chunk(world)
    level=root['Level']
    stand=deepcopy(at(level,0,4,0))
    hopper=deepcopy(at(level,0,3,0))
    if kind=='pi':
        stand['id']=n.String('minecraft:pitweaksfastbrewingstand')
    stand['BrewTime']=n.Short(170)
    stand['Fuel']=n.Byte(8)
    stand['Items']=n.parse_nbt('[{Slot:0b,id:"minecraft:potion",Count:1b,Damage:0s,tag:{Potion:"minecraft:water",display:{Name:"Saved Water Bottle"}}},{Slot:3b,id:"minecraft:sugar",Count:9b,Damage:0s},{Slot:4b,id:"minecraft:blaze_powder",Count:6b,Damage:0s}]')
    hopper['TransferCooldown']=n.Int(0)
    hopper['Items']=n.List[n.Compound]()
    level['TileEntities'].clear()
    # Disk order alone does not establish tick order.
    level['TileEntities'].extend([hopper,stand])
    for x,mode in [(4,'empty'),(8,'duplicate'),(12,'future')]:
        new=deepcopy(stand)
        new['x']=n.Int(x)
        if mode=='empty':
            new['Items']=n.List[n.Compound]()
            new['BrewTime']=n.Short(0)
            new['Fuel']=n.Byte(0)
        elif mode=='duplicate':
            new['Items'].append(deepcopy(new['Items'][0]))
        else:
            new['MaterialAlchemyVersion']=n.Int(3)
            for field in ('Items','Fuel','BrewTime'): del new[field]
            new['FutureField']=n.String('retain this')
        block(level,x,4,0,117)
        level['TileEntities'].append(new)
    write(world,root)

if __name__=='__main__':
    world=sys.argv[2]
    if sys.argv[1]=='setup': setup(world,sys.argv[3])
    inspect(chunk(world)['Level'])
