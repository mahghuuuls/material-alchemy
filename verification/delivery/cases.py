"""Generate the isolated-pack formulas and Toolkit actions for a named verification profile."""
import json
from pathlib import Path

def write(path,value):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(value,indent=2),encoding='utf8')

def seed(folder,profile):
    kinds={'vanilla':[('minecraft:fire_resistance','magma_cream'),('minecraft:instant_health','glistering_melon')],
           'fraction':[('minecraft:fire_resistance','magma_cream')],
           'provider':[('potioncore:archery','feather')], 'extended':[('deliveryprobe:high','quartz')]}[profile]
    make,apply,entries={}, {}, []
    def click(n): return ['devtool client click button %d expect=com.mahghuuuls.materialalchemy.client.ItemsScreen wait=done'%n,wait(8)]
    def wait(t): return {'command':'devtool client screen wait=done','delayTicks':t}
    def pic(tag): return ['devtool client pointer park wait=done','devtool screenshot '+tag+' 4 hide=chat,toasts','devtool await screenshot '+tag]
    for effect,ingredient in kinds:
        if ingredient=='glistering_melon': ingredient='speckled_melon'
        for formnum,form in enumerate(('drinkable','splash','lingering')):
            ticks=(10,21,19)[formnum] if profile=='fraction' else 2400
            key=effect.split(':')[1]+'-'+form
            formula=dict(id='measurement:'+key,name=effect.split(':')[1].replace('_',' ').title(),form=form,effect=effect,
                    baseCost={'minecraft:'+ingredient:1},formCost={},potency=dict(level=5,cost={}))
            formula['yield']=1
            if effect!='minecraft:instant_health': formula['duration']=dict(ticks=ticks,cost={})
            if form=='lingering' and effect!='minecraft:instant_health':
                formula['duration']=[dict(id='first',ticks=ticks,cost={}),dict(id='one_minute',ticks=1200,cost={})]
            write(folder/'formulas'/(key+'.json'),formula)
            slot=len(entries);entries.append(key)
            block='setblock 10 4 12 minecraft:brewing_stand 0 replace {MaterialAlchemyVersion:2,Items:[{Slot:0b,id:"minecraft:'+ingredient+'",Count:1b,Damage:0s},{Slot:1b,id:"minecraft:glass_bottle",Count:1b,Damage:0s}]}'
            steps=['gamerule doTileDrops false','gamerule naturalRegeneration false','gamerule doMobSpawning false','gamemode creative @s','tp @s 10.5 6 12.5 0 90','devtool await chunks 9 9 12 13 200 populated',
                   {'command':'setblock 10 3 12 minecraft:stone','toleratedFailures':['commands.setblock.noChange']},
                   {'command':'setblock 10 4 12 air','toleratedFailures':['commands.setblock.noChange']},block,
                   {'command':'devtool client face block 10 4 12 up wait=done','delayTicks':30},wait(5),'devtool client use wait=done',wait(10)]
            steps+=click(0)+click(10+formnum)+click(30)+pic('delivery-preview-'+key)+click(20)+click(2)
            steps+=['devtool client hover 74 35 ticks=12 screenshot=delivery-tooltip-'+key+' park=true expect=com.mahghuuuls.materialalchemy.client.ItemsScreen wait=done',
                    'devtool client click slot 54 shift expect=com.mahghuuuls.materialalchemy.client.ItemsScreen wait=done',wait(5),
                    'devtool client close wait=done','deliverycheck store %d %s'%(slot,effect)]
            make['brew_'+key]=dict(commands=steps,result=True)
            reload_hover=['tp @s 14.5 6 12.5 0 90',
                          {'command':'devtool client face block 14 4 12 up wait=done','delayTicks':25},
                          'devtool client use wait=done',wait(10),
                          'devtool client hover %d 62 ticks=14 screenshot=delivery-reloaded-%s park=true expect=net.minecraft.client.gui.inventory.GuiChest wait=done'%(88+18*slot,key),
                          'devtool client close wait=done']
            apply['use_'+key]=dict(commands=reload_hover+['gamerule naturalRegeneration false','gamemode survival @s',
                  'deliverycheck apply %d %s %d 5 %d'%(slot,effect,formnum,ticks),
                  {'command':'deliverycheck verify','delayTicks':65},
                  {'command':'deliverycheck after','delayTicks':8}],result=True)
    if profile=='vanilla':
        short=dict(formula,id='measurement:too_short',name='Too Short',effect='minecraft:speed',form='splash',duration={'ticks':20,'cost':{}})
        write(folder/'formulas/short-invalid.json',short)
    write(folder/'delivery.json',dict(make,**apply))
    return entries
