"""Draws every dread texture. Run from anywhere: python make_textures.py. The ruins have a script of their own, ruins.py."""
import random

import chime_model
import cortege
import eggs
import goods
import latchwight
import semblant
import signs
import snuffwick
import tarrier
import undermire
import unlit

# These two share one run of random numbers, so their order matters.
shared = random.Random(11)
tarrier.draw(shared)
semblant.draw(shared)
undermire.draw(random.Random(29))
latchwight.draw(random.Random(41))
eggs.draw()
goods.draw(random.Random(47))
chime_model.draw()
signs.draw(random.Random(53))
snuffwick.draw(random.Random(42))
unlit.draw(random.Random(59))
cortege.draw(random.Random(61))
