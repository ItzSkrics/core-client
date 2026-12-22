"""Signed-distance masks for the liquid-metal logo on the main menu.

liquid_mark.png (256x256, same frame as shard.png/core.png): R = shell SDF, G = core SDF.
liquid_word.png (392x96, same frame as wordmark.png): R = SDF.
SDF encoding: 128 = edge, +8 per pixel inside, -8 per pixel outside (so +-16 px range).
The shell is shard.png drawn three times rotated 120 degrees, exactly like Logo.mark().
"""
import os
import numpy as np
from PIL import Image
from scipy.ndimage import distance_transform_edt

HERE = os.path.dirname(os.path.abspath(__file__))
GUI = os.path.join(os.path.dirname(HERE), 'client-mod/src/main/resources/assets/core-client/textures/gui')


def alpha(name):
    return np.asarray(Image.open(os.path.join(GUI, name)).convert('RGBA'))[..., 3].astype(np.float32) / 255


def sdf(a):
    inside = a >= 0.5
    d_in = distance_transform_edt(inside)
    d_out = distance_transform_edt(~inside)
    d = np.where(inside, d_in - 0.5, -(d_out - 0.5))
    # sub-pixel edge from the antialiased coverage
    edge = (a > 0.02) & (a < 0.98)
    d = np.where(edge, a - 0.5, d)
    return np.clip(128 + d * 8, 0, 255).astype(np.uint8)


shard = Image.open(os.path.join(GUI, 'shard.png')).convert('RGBA')
shell = np.zeros((256, 256), np.float32)
for i in range(3):
    # GUI rotate(+a) turns clockwise on screen; PIL rotates counter-clockwise
    r = shard.rotate(-120 * i, resample=Image.BICUBIC, center=(128, 128))
    shell = np.maximum(shell, np.asarray(r)[..., 3].astype(np.float32) / 255)
core = alpha('core.png')

mark = np.zeros((256, 256, 4), np.uint8)
mark[..., 0] = sdf(shell)
mark[..., 1] = sdf(core)
mark[..., 3] = 255
Image.fromarray(mark, 'RGBA').save(os.path.join(GUI, 'liquid_mark.png'))

word = np.zeros((96, 392, 4), np.uint8)
word[..., 0] = sdf(alpha('wordmark.png'))
word[..., 3] = 255
Image.fromarray(word, 'RGBA').save(os.path.join(GUI, 'liquid_word.png'))
print('liquid masks written')
