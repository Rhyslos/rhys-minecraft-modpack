"""Draws the placeholder textures. Run: python3 build-setup/placeholder_art/make.py"""
import armour
import atlas
import draw
import recolour
import magic_combat_villagers as mcv
import survival_farming_smithing as sfs
import terrain

for step in (sfs.survival, sfs.farming, sfs.blacksmithing, mcv.combat, mcv.archery, mcv.magic, mcv.villagers, terrain.terrain, armour.combat_armour):
    before = len(draw.written)
    step()
    print(f'{step.__name__}: {len(draw.written) - before}')
assert len(set(draw.written)) == len(draw.written), 'the same texture was drawn twice'
print('total', len(draw.written))
atlas.draw_all()
recolour.draw_all()
