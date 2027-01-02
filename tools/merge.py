#!/usr/bin/env python3
"""Menggabungkan jar Fabric, NeoForge, dan Forge menjadi satu: merge.py hasil fabric neoforge forge."""
import sys
import zipfile

out, fabric, neoforge, forge = sys.argv[1:]
with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as merged:
    with zipfile.ZipFile(fabric) as jar:
        for name in jar.namelist():
            merged.writestr(name, jar.read(name))
    have = set(merged.namelist())
    for path, own, extra in (
            (neoforge, 'vocalmouth/neoforge/', ['META-INF/neoforge.mods.toml', 'icon.png']),
            (forge, 'vocalmouth/forge/', ['META-INF/mods.toml', 'pack.mcmeta', 'icon.png'])):
        with zipfile.ZipFile(path) as jar:
            for name in jar.namelist():
                if name.endswith('.class') and not name.startswith(own) and name not in have:
                    sys.exit(f'{path}: {name} tidak ada di jar Fabric')
                if (name.startswith(own) or name in extra) and name not in have:
                    merged.writestr(name, jar.read(name))
                    have.add(name)
    for needed in ('fabric.mod.json', 'META-INF/neoforge.mods.toml', 'META-INF/mods.toml', 'icon.png',
                   'vocalmouth/neoforge/VocalMouthNeoForge.class', 'vocalmouth/forge/VocalMouthForge.class'):
        if needed not in have:
            sys.exit(f'{needed} tidak ada di jar gabungan')
print(out, len(have), 'berkas')
