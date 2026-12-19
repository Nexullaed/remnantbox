# Plan: offline file storage (documents in My Box)

Not built yet. This is the design the Documents stage will follow, so the database added in 0.2.0 does not need to change shape.

## Where things live
- File bytes: the app's private folder, `filesDir/documents/<uuid>`. No other app can read it, no storage permission is needed,
  and it is removed with the app.
- Metadata: a Room `DocumentEntity` (added then, with a migration): `id` (UUID), `courseId`, optional `folderId`,
  `displayName`, `mimeType`, `sizeBytes`, `storedFileName`, `createdAt`, `updatedAt`, later `syncStatus`.
- The database never stores file bytes.

## Import (Android document picker only)
1. Student picks a file with the system picker. No broad storage permission.
2. Check size first (cap, for example 50 MB) and type (PDF and TXT first).
3. Check the file's first bytes, not just its name (`%PDF-` for PDF); reject mismatches.
4. Copy the stream into `documents/<new uuid>` in a background coroutine, counting bytes and stopping at the cap.
5. Insert the metadata row. If the insert fails, delete the copied file; if the copy fails, insert nothing.

## Security rules
- The stored file name is always a generated UUID. The student's file name is only a sanitised label (`displayName`). This blocks path traversal.
- Never open a path that came from outside the app. Always resolve `File(documentsDir, storedFileName)` and confirm it stays inside `documentsDir`.
- Treat every imported file as untrusted: render PDFs with `PdfRenderer`, show TXT as plain text, never execute or load it as HTML.
- Do not expose the folder with a `FileProvider` unless sharing is added, and then only for single files with temporary permission.
- Deleting a document deletes the row and the file together; a start-up check removes orphan files and rows without files.
- Report storage use in Profile; refuse imports when free space is low.

## Later (sync stage)
Upload by `id`, keep `syncStatus` (local, pending upload, synced), and let the server verify ownership on every request.
