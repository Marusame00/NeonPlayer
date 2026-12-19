# How NeonPlayer saves tag edits

NeonPlayer never writes to your audio files. Tag edits are stored in the app's
own database, next to the library index.

## What that means

- Editing a title, artist, album, album artist, track number, disc number or year
  changes what NeonPlayer shows and sorts by. The file on disk is untouched.
- Other players will still show the original tags.
- Because the edit is not in the file, a rescan has to decide what to do with it.

## Keep tag edits on rescan

Settings, Library, **Keep tag edits on rescan** (on by default).

- **On** — a rescan keeps your edits. The app marks edited rows and re-applies
  them over whatever the scanner reads from the file.
- **Off** — a rescan restores the tags from the file, discarding your edits.

Turning it off does not erase anything immediately. It only changes what the
next rescan does.

## Why not write to the file

Writing tags back through `MediaStore` was built and tested on Android 16 and
does not work. Even with `MANAGE_EXTERNAL_STORAGE` granted, `MediaProvider`
logs `Ignoring mutation of title/artist/album/track` and keeps the old values,
so `ContentResolver.update` returns 0 rows. The permission unlocks the URI but
not the metadata columns for an app that does not own the file.

Writing the tag bytes directly, or through a SAF folder grant, would work but
needs a tag writer per format (MP3, FLAC, OGG, M4A, OPUS) and a folder the user
picks. That is not implemented.

## If you need the tags in the file

Use a dedicated tag editor on the file itself, then rescan in NeonPlayer with
**Keep tag edits on rescan** off so the file's values win.
