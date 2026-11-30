# Farm editor preview

The farm editor runs only in the browser preview; it is not integrated into the Android launcher. Serve `preview/` over HTTP (for example `python3 preview/serve.py`). The 3D renderer uses the vendored Three.js build under its MIT license. On browsers without WebGL, the editor announces and uses a 2D fallback; the fallback cannot display the 3D elevation geometry.

The map contains 100 × 100 cells, each 256 world units. The orthographic 3D camera has a saved 0–60° tilt; play mode uses the same tilt. Pinch is not used for zoom: editor zoom buttons adjust it. In the editor, use two fingers to pan the canvas. The move icon is for dragging an object, not the camera; the minimap is informational. On narrow screens the phone preview becomes smaller to leave room for the toolbar.

The elevation selector raises or lowers a tile between levels 0 and 5, and marks a tile as a stair. Two adjacent walkable tiles at the same level connect normally; a one-level difference is passable only if either tile has a stair. Larger differences are impassable. Stairs are rendered on the lower tile toward connected higher tiles. A multi-cell object must remain on a level surface, within the map and clear of other objects, water and the character. Moving and resizing are undoable.

Designs are saved in browser storage or exported as JSON. Version 6 adds elevation and stair data; versions 1–5 migrate with level-zero terrain without changing map positions. Play runs on a disposable copy. The canvas uses a limited, muted e-paper-inspired palette on an ordinary display, not physical e-paper emulation. Rendering and touch behavior have not been verified on a physical device.
