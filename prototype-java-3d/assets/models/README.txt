=== CARA MEMASANG MODEL 3D BLENDER (.glb) KE FORTRESSGUARD JAVA 3D (LibGDX) ===

Export model 3D dari Blender:
  File -> Export -> glTF 2.0 (.glb/.gltf)
  Format: glTF Binary (.glb)
  Centang: +Y Up, Apply Modifiers

Lalu simpan berkas .glb ke folder ini (prototype-java-3d/assets/models/) dengan nama:
  - fortress.glb : Markas Utama (Benteng 4 menara)
  - archer.glb   : Menara Pemanah
  - cannon.glb   : Menara Meriam
  - ice.glb      : Menara Es
  - knight.glb   : Ksatria Pedang
  - shield.glb   : Penjaga Perisai
  - goblin.glb   : Musuh Biasa
  - boss.glb     : Musuh Bos

AssetManagerJava3D akan otomatis memuat .glb yang ada di folder ini,
dan memakai model 3D prosedural bawaan LibGDX jika .glb belum tersedia.
