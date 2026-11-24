=== CARA MEMASANG ASSET 3D BLENDER (.glb) KE FORTRESSGUARD 3D ===

Export model 3D dari Blender:
  File -> Export -> glTF 2.0 (.glb/.gltf)
  Format: glTF Binary (.glb)
  Centang: +Y Up, Apply Modifiers

Lalu taruh berkas .glb ke folder ini (prototype-3d/public/models/) dengan nama:
  - fortress.glb   : Markas Utama (Benteng 4 menara)
  - archer.glb     : Menara Pemanah
  - cannon.glb     : Menara Meriam
  - ice.glb        : Menara Es
  - knight.glb     : Ksatria Pedang
  - shield.glb     : Penjaga Perisai
  - goblin.glb     : Musuh Biasa
  - boss.glb       : Musuh Bos

Game akan OTOMATIS mendeteksi dan memuat .glb yang tersedia,
dan otomatis memakai model 3D prosedural bawaan jika berkas .glb belum ada.
