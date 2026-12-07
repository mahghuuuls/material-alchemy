"""Material Alchemy's 50-effect browsing fixture; the extension profile adds Flight."""
import json
from pathlib import Path

VANILLA = 'fire_resistance speed water_breathing haste slowness mining_fatigue strength instant_health instant_damage jump_boost nausea regeneration resistance invisibility blindness night_vision hunger weakness poison wither health_boost absorption saturation glowing levitation luck unluck'.split()
PROVIDER = 'archery recoil weight drown klutz vulnerable antidote purity slow_fall solid_core climb step_up perplexity spin repair rust revival reach magic_focus magic_inhibition magic_shield broken_magic_shield curse'.split()
FORMS = ['drinkable','splash','lingering']
def write(path,value):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(value,indent=2),encoding='utf8')

def catalog(folder,extended=False):
    levels={str(i):dict(level=i,cost={} if i==1 else {'minecraft:nether_star' if i==5 else 'minecraft:glowstone_dust':1}) for i in range(1,6)}
    times={'short':dict(ticks=3600,cost={}), 'medium':dict(ticks=7200,cost={'minecraft:redstone':1}),
           'long':dict(ticks=10800,cost={'minecraft:redstone':3})}
    write(folder/'tiers.json',dict(potency=levels,duration=times))
    for i,key in enumerate(VANILLA+PROVIDER+(['flight'] if extended else [])):
        effect=('minecraft:' if i<len(VANILLA) else 'potioncore:')+key
        base={'fire_resistance':'magma_cream','speed':'sugar','water_breathing':'fish','haste':'gold_nugget','flight':'feather'}.get(key,'ghast_tear')
        name={'speed':'Speed','instant_health':'Instant Health','broken_magic_shield':'Broken Shield','magic_inhibition':'Magic Inhibition','curse':'Random Negative Effect'}.get(key,key.replace('_',' ').title())
        for n,form in enumerate(FORMS):
            f=dict(id='expedition:'+key+'_'+form,name=name,effect=effect,form=form,baseCost={'minecraft:'+base:1},
                   potency=list(levels),formCost={} if n==0 else {'minecraft:'+('gunpowder' if n==1 else 'dragon_breath'):1})
            f['yield']=3
            if key=='instant_health' and form=='splash':f['name']='Splash Healing'
            if key not in ['instant_health','instant_damage','saturation','curse']:f['duration']='medium' if key=='speed' else 'short'
            write(folder/'formulas'/('%03d-%s.json'%(i,form)),f)
            if key=='fire_resistance' and n==0:
                write(folder/'formulas/999-alternative.json',dict(f,id='expedition:blaze_distillate',name='Blaze Distillate',baseCost={'minecraft:blaze_rod':1}))

def walkthrough(extended=False):
    screen=' expect=com.mahghuuuls.materialalchemy.client.ItemsScreen wait=done'
    def wait(n):return {'command':'devtool client screen wait=done','delayTicks':n}
    def click(i):return ['devtool client click button '+str(i)+screen,wait(6)]
    def photo(name):return ['devtool client pointer park wait=done','devtool screenshot '+name+' 4 hide=chat,toasts','devtool await screenshot '+name]
    def hover(y,name):return ['devtool client hover 110 %d ticks=12 screenshot=%s park=true'%(y,name)+screen]
    def search(text):return ['devtool client click at 170 17 left'+screen,'devtool client type '+text,wait(4)]
    stock=[('magma_cream',4),('glass_bottle',24),('sugar',2),('fish',2),('gold_nugget',2),('nether_star',2),('redstone',6),('gunpowder',4),('glowstone_dust',4)]
    if extended:stock=[('feather',1),('glass_bottle',3)]
    raw=','.join('{Slot:%db,id:"minecraft:%s",Count:%db,Damage:0s}'%(i,k,n) for i,(k,n) in enumerate(stock))
    setup=['gamerule doTileDrops false','gamemode creative @s','tp @s 10.5 6 12.5 0 90','devtool await chunks 9 9 12 13 200 populated',
           'setblock 10 3 12 minecraft:stone','setblock 10 4 12 minecraft:brewing_stand 0 replace {MaterialAlchemyVersion:2,Items:['+raw+']}',
           {'command':'devtool client face block 10 4 12 up wait=done','delayTicks':30},'devtool client use wait=done',wait(12)]
    if extended:
        steps=click(3)+search('flight')+photo('extension-search')+click(30)+hover(42,'extension-recipe')+click(0)+click(30)+click(20)+click(2)+photo('extension-output')
    else:
        steps=click(0)+photo('brew-list')+click(11)+photo('brew-splash')+click(10)+click(51)*4+click(50)+click(51)+['devtool client hover 110 42 ticks=12 screenshot=list-bill park=true'+screen]+click(30)+photo('brew-level-v')+['devtool client hover 175 102 ticks=12 screenshot=level-v-bill park=true'+screen]
        steps+=click(3)+photo('recipes-list')+search('fire')+photo('recipes-search')+click(30)+photo('recipes-forms')+hover(42,'recipes-missing')
        steps+=hover(61,'recipes-level-v')
        steps+=click(0)+click(30)+click(20)+click(2)+photo('collected-batch')
    if extended:
        steps+=['testforblock 10 4 12 minecraft:brewing_stand -1 {Items:[{Slot:54b,Count:1b,tag:{materialalchemy:{effect:"potioncore:flight"}}},{Slot:55b,Count:1b},{Slot:56b,Count:1b}]}',
                'devtool client hover 74 35 ticks=10 screenshot=extension-tooltip park=true'+screen]
    else:
        steps+=['testforblock 10 4 12 minecraft:brewing_stand -1 {Items:[{Slot:54b,Count:1b,tag:{CustomPotionEffects:[{Id:12b,Amplifier:4b,Duration:3600}]}},{Slot:55b,Count:1b},{Slot:56b,Count:1b},{Slot:5b,Count:1b},{Slot:6b,Count:6b}]}']
        steps+=click(1)+photo('items-stock')+click(3)+['devtool client click at 170 17 left'+screen,'devtool client type key=backspace times=4','devtool client type Random Negative Effect',wait(4)]+photo('long-label')
        steps+=click(30)+hover(42,'long-label-detail')+click(0)
        steps+=['setblock 10 5 12 minecraft:hopper 0 replace {Items:[{Slot:0b,id:"minecraft:blaze_rod",Count:1b}]}',wait(24)]+click(15)+photo('hopper-refresh')+click(30)+photo('hopper-detail')
        steps+=['replaceitem block 10 4 12 slot.container.9 minecraft:air',wait(10)]+photo('disabled-brew')+['devtool client hover 175 102 ticks=12 screenshot=missing-bill park=true'+screen]
    return {'browse':dict(commands=setup+steps+['devtool client close wait=done'],result=True)}
