"""Cleanroom comparison using stand-produced bottles and real client input."""
import json


def save(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')


def fixture(folder, profile):
    limiter = profile in ('limiter', 'combined')
    legacy = profile == 'legacy'
    formulas = {}
    forms = ('drinkable', 'splash', 'lingering')
    for effect, levels in [('fire_resistance', (1, 5)), ('speed', (1,)), ('instant_health', (1, 2))]:
        for level in levels:
            for form in forms:
                key = f'{effect}_{form}_{level}'
                formula = dict(id='trial:' + key, name=effect.replace('_', ' ').title(), form=form,
                               effect='minecraft:' + effect, baseCost={'minecraft:redstone': 1}, formCost={},
                               potency=[str(level)], duration='standard')
                formula['yield'] = 1
                formulas[key] = formula
                save(folder/'formulas'/(key+'.json'), formula)
    save(folder/'tiers.json', dict(potency={str(n):dict(level=n, cost={}) for n in (1,2,5)},
                                   duration={'standard':dict(ticks=2400, cost={})}))
    bundles = {}
    def test(name, actions):
        commands = ['gamerule naturalRegeneration false', 'gamerule doMobSpawning false',
                    'gamemode survival @s', 'tp @s 30.5 4 12.5 0 -45',
                    'devtool await chunks 26 10 32 16 200 populated','alchemytrial reset']
        if limiter:
            commands.append('osmp resetcooldowns @s all')
        for key, label in actions:
            if key == 'resetcd':
                if limiter: commands.append('osmp resetcooldowns @s drinking')
                continue
            form = formulas[key]['form']
            commands += ['alchemytrial equip '+key+' '+label,
                         dict(command='devtool client '+('hold use 36' if form=='drinkable' else 'use')+' wait=done', delayTicks=8),
                         dict(command='alchemytrial observe', delayTicks=65 if form=='lingering' else 12)]
            if limiter: commands.append('osmp inspect @s')
            if label in ('scale1','scale5'): commands.append('alchemytrial damage')
            if label in ('cap_drinkable','cooldown_drink'):
                commands += ['devtool screenshot hud-'+label+' 4 hide=chat,toasts','devtool await screenshot hud-'+label]
        bundles[name] = dict(commands=commands, result=True)
    if not legacy:
        for n in (1,5): test('scale'+str(n), [(f'fire_resistance_drinkable_{n}', 'scale'+str(n))])
        test('cooldown',[('speed_drinkable_1','cooldown_seed'),('fire_resistance_drinkable_1','cooldown_drink')])
        for form in forms:
            stack=f'fire_resistance_{form}_1'
            test('open_'+form,[(stack,'open_'+form)])
            test('cap_'+form,[('speed_drinkable_1','cap_seed_'+form),('resetcd',''),(stack,'cap_'+form)])
    for form in forms:
        test('heal_'+form, [('instant_health_drinkable_2','heal_seed_'+form),
                            ('resetcd',''),(f'instant_health_{form}_2','heal_'+form)])
    if limiter:
        # One recipient is already at the beneficial-effect cap. A nearby mob is
        # outside the provider's player-only limit and receives the very same throw.
        for form in ('splash', 'lingering'):
            key='mixed_'+form
            test(key,[('speed_drinkable_1','mixed_seed_'+form),
                      (f'fire_resistance_{form}_1',key)])
            cmds=bundles[key]['commands']
            index=cmds.index('alchemytrial equip fire_resistance_'+form+'_1 '+key)
            cmds[index:index]=['summon minecraft:cow 30.5 4 13.4 {NoAI:1b,Silent:1b,Tags:["trial_neighbor"]}']
            cmds.extend(['testfor @e[type=cow,tag=trial_neighbor] {ActiveEffects:[{Id:12b,Amplifier:0b}]}',
                         'kill @e[type=cow,tag=trial_neighbor]'])
        test('allowed_hud',[('fire_resistance_drinkable_1','allowed_hud')])
        cmds=bundles['allowed_hud']['commands']
        cmds.extend(['devtool screenshot hud-allowed 4 hide=chat,toasts','devtool await screenshot hud-allowed'])
    save(folder/'cases.json',bundles)
    return list(bundles)

