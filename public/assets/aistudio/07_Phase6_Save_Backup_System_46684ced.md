# PROMPT 7 OF 8 — PHASE 6: SAVE BACKUP, EXPORT/IMPORT, RBD AUTOSAVES
# Paste after Phase 5 is applied and committed. Produce code this time.

## Goal

Bulletproof saving: a rotating backup slot system, off-device export/import as
JSON, and Return by Death autosaves that label each pre-death snapshot with
its death cause — reinforcing the loop narrative.

## Files

- MODIFY data/SaveEntities.kt — BackupSlot entity/DAO (or generalized slot
  table) + Room Migration + backup rotation + export/import + schema version
- MODIFY engine/GameEngine.kt — backup-on-save flow, RbD pre-death snapshots
- MODIFY ui/MainMenuAndRbd.kt — BACKUP list UI (restore/delete/export), death
  label display on the RbD screen
- MODIFY engine/GameBalance.kt — SAVE section

## Spec A — Rotating backup

- Every manual save first copies the CURRENT payload of that slot into a
  backup row: slotId = 90 + (System.currentTimeMillis() % 10), label
  "BACKUP <yyyy-MM-dd HH:mm> — <slot source>".
- Rotation cap: keep the newest 5 backups per source slot; older ones deleted.
- Restoring a backup writes it back to the chosen slot (0–3) after a confirm
  dialog; deleting a backup asks once.

## Spec B — Export / import (off-device safety)

- Export: serializes a slot (or a backup) to JSON with a schemaVersion field
  (current save schema version constant) + exportedAt timestamp + appVersion;
  hands the string to the Android Sharesheet (ACTION_SEND, text/plain) and
  copies it to the clipboard; toast confirms.
- Import: paste or share-into the app; validate schemaVersion (accept current,
  reject older with a clear message), validate item/skill ids against catalogs
  (unknown ids → fail with a list, not silent data loss), then write into the
  chosen slot.

## Spec C — Return by Death autosaves

- Extend the existing autoSaveQuick(): on each death, BEFORE the rewind, write
  a snapshot labeled with the death cause, e.g. "RBD: Elsa — Bowel Hunter
  Grab (Back Alley)" or "RBD: Wolgarm Alpha — Pounce (Forest Trail)".
- The RbD screen (MainMenuAndRbd.kt) shows the death cause line under the
  rewind text — the loop narrative made tangible.
- Rotation: keep the newest 5 RBD snapshots; they do NOT count against the
  manual backup cap.
- Loop counter, bestiary, and skill data (Phase 4) persist across rewinds as
  they already do — verify no regression.

## Spec D — Room migration

- New table (or generalized slots) via a proper Migration from the current
  schema; existing saves 0–3 must load untouched. Never destructive.

## Output

PLAN first, then complete files, then PHASE REPORT with acceptance tests:
save twice → a BACKUP row exists and restores; export → clipboard/share shows
valid JSON with schemaVersion; import a tampered file → rejected with reasons;
die to Elsa → an RBD snapshot labeled with her grab exists and the death cause
shows on the RbD screen; old save loads after migration.
