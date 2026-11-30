# Farm editor preview

The farm editor runs only in the browser preview; it is not integrated into the Android launcher. Serve `preview/` over HTTP (for example `python3 preview/serve.py`). The map, objects and character use Canvas 2D and original pixel-art sprites; no WebGL is required.

The map contains 100 × 100 cells, each 256 world units. The saved 0–60° camera tilt is reused in play. This is a 2.5D approximation: floor tiles are vertically compressed and shifted for elevation, with upright sprites and drawn cliff faces, not a perspective 3D camera. At 0° elevation has no visible vertical offset. Editor zoom buttons adjust the view. In the editor, use two fingers to pan the canvas. The move icon is for dragging an object, not the camera; the minimap is informational. On narrow screens the phone preview becomes smaller to leave room for the toolbar.

The elevation selector raises or lowers a tile between levels 0 and 5, and marks a tile as a stair. Two adjacent walkable tiles at the same level connect normally; a one-level difference is passable only if either tile has a stair. Larger differences are impassable. Stair markings appear on the lower tile toward connected higher tiles. A multi-cell object must remain on a level surface, within the map and clear of other objects, water and the character. Moving and resizing are undoable.

Designs are saved in browser storage or exported as JSON. Version 6 adds elevation and stair data; versions 1–5 migrate with level-zero terrain without changing map positions. Play runs on a disposable copy. Art uses a limited, muted e-paper-inspired palette on an ordinary display, not physical e-paper emulation. Rendering and touch behavior have not been verified on a physical device.
