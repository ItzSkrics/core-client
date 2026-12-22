# Turns 3D models (GLB from Meshy) into compact meshes the client mod draws as cosmetics.
#   python brand/meshes.py            -> converts every entry in brand/models.json
# Each entry: {"id": "dragon_wings", "glb": "models/dragon_wings.glb", "size": 22,
#              "offset": [0, 4, 3], "rotate": [0, 180, 0], "max_tris": 4000}
#   size    : longest side in Minecraft model pixels (a head is 8, a body 12 tall)
#   offset  : where its centre sits, in pixels, relative to the head or body pivot (y points down)
#   rotate  : degrees around x, y, z applied before placing (fix how Meshy faced it)
# Output: client-mod/.../models/<id>.cmesh and textures/cosmetic/<id>.png
# Needs: pip install trimesh pillow numpy
import json, os, struct, sys
import numpy as np, trimesh
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, 'client-mod/src/main/resources/assets/core-client')
OUT_MESH = os.path.join(ASSETS, 'models'); OUT_TEX = os.path.join(ASSETS, 'textures/cosmetic')

def load(path):
    scene = trimesh.load(path, force='scene')
    meshes = [g.copy().apply_transform(scene.graph.get(name)[0]) if name in scene.graph.nodes else g
              for name, g in scene.geometry.items()]
    if not meshes:
        raise SystemExit(f'{path}: no geometry')
    return meshes

def texture_of(mesh):
    vis = getattr(mesh, 'visual', None)
    mat = getattr(vis, 'material', None)
    img = None
    if mat is not None:
        img = getattr(mat, 'baseColorTexture', None) or getattr(mat, 'image', None)
    return img

def convert(entry):
    meshes = load(os.path.join(HERE, entry['glb']))
    if len(meshes) > 1:
        print(f"  {entry['id']}: {len(meshes)} parts, using the first textured one")
    mesh = next((m for m in meshes if texture_of(m) is not None), meshes[0])
    tris = len(mesh.faces)
    if tris > entry.get('max_tris', 6000):
        print(f"  WARNING {entry['id']}: {tris} triangles (budget {entry.get('max_tris', 6000)}). Remesh it lower in Meshy.")
    v = np.asarray(mesh.vertices, dtype=np.float64)
    n = np.asarray(mesh.vertex_normals, dtype=np.float64)
    uv = getattr(mesh.visual, 'uv', None)
    uv = np.zeros((len(v), 2)) if uv is None else np.asarray(uv, dtype=np.float64)

    # rotate (glTF is y-up), centre, scale to size, flip to Minecraft model space (y down, -z front)
    rx, ry, rz = [np.radians(a) for a in entry.get('rotate', [0, 0, 0])]
    R = trimesh.transformations.euler_matrix(rx, ry, rz, 'sxyz')[:3, :3]
    v = v @ R.T; n = n @ R.T
    lo, hi = v.min(0), v.max(0)
    v = (v - (lo + hi) / 2) * (entry['size'] / max(hi - lo))
    v[:, 1] *= -1; n[:, 1] *= -1
    v[:, 2] *= -1; n[:, 2] *= -1     # glTF faces +z; Minecraft models face -z
    v += np.asarray(entry.get('offset', [0, 0, 0]), dtype=np.float64)
    faces = np.asarray(mesh.faces, dtype=np.int32)
    faces = faces[:, ::-1] if np.linalg.det(np.diag([1, -1, -1]) @ R) < 0 else faces  # keep winding outward

    os.makedirs(OUT_MESH, exist_ok=True); os.makedirs(OUT_TEX, exist_ok=True)
    with open(os.path.join(OUT_MESH, entry['id'] + '.cmesh'), 'wb') as f:
        f.write(b'CMSH'); f.write(struct.pack('<iii', 1, len(v), len(faces) * 3))
        data = np.hstack([v, uv[:, :2] * [1, -1] + [0, 1], n]).astype('<f4')  # flip v for Minecraft
        f.write(data.tobytes()); f.write(faces.astype('<i4').tobytes())
    img = texture_of(mesh)
    img = (img.convert('RGBA') if img is not None else Image.new('RGBA', (16, 16), (255, 255, 255, 255)))
    side = min(512, max(img.size))
    img.resize((side, side), Image.LANCZOS).save(os.path.join(OUT_TEX, entry['id'] + '.png'))
    print(f"  {entry['id']}: {len(v)} vertices, {len(faces)} triangles, texture {side}px")

if __name__ == '__main__':
    cfg = os.path.join(HERE, 'models.json')
    entries = json.load(open(cfg)) if os.path.exists(cfg) else []
    if not entries:
        print('No models in brand/models.json yet.'); sys.exit(0)
    for e in entries:
        convert(e)
