"""Pack-side fixtures and Toolkit steps for automation checks."""
def formula(n):
    return dict(id='stock:batch'+str(n),name='Fire Resistance',form='drinkable',effect='minecraft:fire_resistance',
                baseCost={'minecraft:magma_cream':1},formCost={},potency={'level':1,'cost':{}},duration={'ticks':3600,'cost':{}},yield_=n)

def bundle():
    return {'stock':{'commands':['tp @s 1028 104 1028','devtool await chunks 1028 1028 1028 1028 200 populated',
             'stockcheck seed',{'command':'stockcheck brew','delayTicks':80},
             {'command':'stockcheck freeze','delayTicks':80}],'result':True}}
