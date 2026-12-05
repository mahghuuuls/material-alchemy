"""Seed one disposable integrated-client config before launch."""
import json
from pathlib import Path
import sys

root, scenario = Path(sys.argv[1]), sys.argv[2]
config = root/'config/materialalchemy'
formulas = config/'formulas'
formulas.mkdir(parents=True,exist_ok=True)
def write(path, value):
    path.write_text(json.dumps(value,indent=2),encoding='utf8')
party=Path(__file__).resolve().parents[1]/'party/formulas/fire_resistance.json'
local=json.loads(party.read_text())
local.update(id='check:local',name='Local Fire')
write(formulas/'01_local.json',local)
shared=dict(potency={'normal':dict(level=1,cost={})},duration={
    'quick':dict(ticks=1200,cost={'minecraft:sugar':1}),
    'long':dict(ticks=3600,cost={'minecraft:redstone':2})})
other=dict(local,id='check:shared',name='Shared Fire',baseCost={'minecraft:blaze_powder':1},
           potency=['normal',dict(id='strong',level=2,cost={'minecraft:iron_ingot':1})], duration=['quick',dict(ref='long',cost={'minecraft:coal':1})])
write(formulas/'02_shared.json',other)
heal=dict(local,id='check:heal',effect='minecraft:instant_health',name='Splash Healing',form='splash')
heal['yield']=1
heal.pop('duration')
write(formulas/'03_heal.json',heal)
if scenario=='bad-formula':
    (formulas/'02_shared.json').write_text('{')
    broken=dict(local,id='check:missing_name'); broken.pop('name')
    write(formulas/'04_incomplete.json',broken)
elif scenario=='bad-tier':
    shared['duration']['long']['ticks']=-4
elif scenario=='bad-file':
    shared=None
if shared is None: (config/'tiers.json').write_text('{')
else: write(config/'tiers.json',shared)

# Drive the ordinary screen, then inspect the tile's committed potion stacks.
old=json.loads((party.parents[2]/'toolkit/party.json').read_text())['party_batch']['commands']
end=next(i for i,c in enumerate(old) if isinstance(c,str) and 'click button 0 ' in c)
commands=old[:end]
setblock=next(i for i,c in enumerate(commands) if isinstance(c,str) and c.startswith('setblock 10 4 12 minecraft:brewing_stand'))
commands[setblock]='setblock 10 4 12 minecraft:brewing_stand 0 replace {MaterialAlchemyVersion:2,Items:[{Slot:0b,id:"minecraft:magma_cream",Count:1b,Damage:0s},{Slot:1b,id:"minecraft:redstone",Count:1b,Damage:0s},{Slot:2b,id:"minecraft:glass_bottle",Count:3b,Damage:0s},{Slot:3b,id:"minecraft:blaze_powder",Count:1b,Damage:0s},{Slot:4b,id:"minecraft:coal",Count:1b,Damage:0s},{Slot:5b,id:"minecraft:sugar",Count:1b,Damage:0s},{Slot:6b,id:"minecraft:iron_ingot",Count:1b,Damage:0s}]}'
def click(n):
    return ['devtool client click button %d expect=com.mahghuuuls.materialalchemy.client.ItemsScreen wait=done'%n,
            {'command':'devtool client screen wait=done','delayTicks':10}]
def picture(name):
    tag='catalog-'+scenario+'-'+name
    return ['devtool client pointer park wait=done','devtool screenshot '+tag+' 4 hide=chat,toasts','devtool await screenshot '+tag]
commands+=click(3)+picture('recipes')+click(0)+picture('affordable')+click(31 if scenario=='valid' else 30)+picture('initial')
if scenario=='valid': commands+=click(22)+click(23)
commands+=picture('preview')+click(20)
commands+=click(2)+picture('output')+['testforblock 10 4 12 minecraft:brewing_stand -1 {Items:[{Slot:54b,Count:1b,tag:{CustomPotionEffects:[{Id:12b,Amplifier:0b,Duration:3600}]}},{Slot:55b,Count:1b},{Slot:56b,Count:1b}]}','devtool client close wait=done']
if scenario=='valid':
    commands[-2]=commands[-2].replace('Amplifier:0b','Amplifier:1b')
bundles=root/'config/devtool/bundles'
bundles.mkdir(parents=True,exist_ok=True)
write(bundles/'catalog.json',dict(catalog_check=dict(commands=commands,result=True)))
