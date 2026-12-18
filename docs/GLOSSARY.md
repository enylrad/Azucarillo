# Glossary

One name per concept, in the documents and the conversation. Where the code uses another, the table says which: it is not
renamed only for that. Add a term when it appears. "Not" lists the names that are not used for it.

## Rotations

| Term | Meaning | Not | In the code | Spanish | Valencian |
| --- | --- | --- | --- | --- | --- |
| Injection | One dose of insulin marked as done: where, when and for which meal. Never how much | Dose, shot | `Injection` | Pinchazo | Punxada |
| Blood sugar check | One prick to measure, marked as done: which finger and when. Never the reading | Test, glucose | `Measurement` | Medición | Mesurament |
| Zone | A part of the body with its own rotation: tummy, arms or legs | Area, region | `Zone` | Zona: barriga, brazos, piernas | Zona: panxa, braços, cames |
| Point | One of the 7 numbered places on each side of a zone | Spot | `Site` | Punto | Punt |
| Finger | One of the ten places to prick for a check. It is not a point | Point | `Fingertip`, and `Finger` without its side | Dedo | Dit |
| Side | The child's own left or right, never the viewer's | | `Side` | Izquierda, derecha | Esquerra, dreta |
| Template | The family's paper drawing with the numbered points: one for the tummy, one for a limb | Stencil | `Template` | Plantilla | Plantilla |
| Rotation | The order in which points, or fingers, take turns | Sequence | `Rotation`, `Round` | | |
| Cursor | Where the next use goes in that order. It only moves when one is marked, corrected or chosen by hand | Index, position | `cursor` | | |
| Turned off | A point or a finger the family does not use. It is skipped | Deleted, hidden | `disabled` | Desactivado | Desactivat |
| Meal | One of the five moments of the day with an injection | Slot | `Meal` | Desayuno, almuerzo, comida, merienda, cena | Desdejuni, esmorzar, dinar, berenar, sopar |
| Undo | Taking back what was just marked, for a few seconds. Later it is a correction | | `undo`, `InjectionReceipt` | Deshacer | Desfer |
| Control | The screen with the map and the history of the injections. The checks have one like it | Stats | `ControlScreen`, in `feature:history` | Mis pinchazos | Les meues punxades |

## Sharing

| Term | Meaning | Not | In the code | Spanish | Valencian |
| --- | --- | --- | --- | --- | --- |
| Child's phone | The one where injections are marked. It is the only one that writes | Master, main phone | `AppRole`, `Family.owner` | | |
| Parent's phone | One that follows the child's and only looks | Client | `parentMode`, `LinkedPhone` | | |
| Sharing | What the child's phone does with the data once a parent's is linked | | `core:sync`, `SyncStatus.Sharing` | Compartir | Compartir |
| Following | What a parent's phone does | | `SyncStatus.Following` | | |
| Family | The child's phone and the ones that follow it, with their key | Group, account | `Family` | | |
| Family key | What seals the shared data. It only travels in the pairing code | Password | `FamilyCrypto` | | |
| Pairing code | The QR code a parent scans to link their phone | Token | `PairingCode` | Código | Codi |
| New code | Starting a new family, so the linked phones stop following | Reset | | Código nuevo | Codi nou |
| Sealed | Encrypted with a key and protected from changes | | `Sealed` | | |
| Missed-injection alert | What warns a parent when a meal goes by without its injection | | `ParentAlerts` | Aviso | Avís |
| Reminder | What tells the child it is time for a meal's injection | Alarm | `MealReminders` | Recordatorio | Recordatori |
| Backup | A file with all the data, where the family chose to keep it | Export | `Backup` | Copia de seguridad | Còpia de seguretat |
