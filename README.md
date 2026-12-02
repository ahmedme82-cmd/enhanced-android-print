# Enhanced Android Print

A drop-in Android library that replaces the limited system print dialog with a richer one.
Main feature: **booklet (saddle-stitch) printing**. Also: N-up (1/2/4 per sheet), signatures,
odd/even pages, force colour or mono, scale, margins, paper size.

Docs site: enable GitHub Pages on `/docs` (see below).

## What it does

You give it a PDF `Uri`. It shows a Material 3 options sheet, builds a new imposed PDF
(pages reordered and placed on landscape sheets), and hands it to the Android `PrintManager`.

## Add to your app

1. Copy the `library/` folder into your project (or publish it to your own Maven repo).
2. `settings.gradle.kts`: `include(":library")`
3. App `build.gradle.kts`: `implementation(project(":library"))`
4. Your app must use Jetpack Compose-compatible activities (`ComponentActivity`).

## Use

```kotlin
// With the options dialog
EnhancedPrintHelper.showOptionsAndPrint(activity, pdfUri, "My document")

// Or directly, no dialog
EnhancedPrintHelper.print(
    context, pdfUri, "My booklet",
    PrintOptions(booklet = true, signatureSize = 16, paper = PaperSize.A4)
)
```

## API overview

| Class | Role |
|---|---|
| `PrintOptions` | Data class: booklet, signatureSize, pagesPerSheet, scale, marginPt, duplex, colorMode, pageFilter, paper, duplexPass, reverseBacks, rotateBacks180 |
| `BookletImposer` | Pure Kotlin page-order logic. Unit tested. |
| `PdfImposer` (internal) | Renders source pages onto new sheets with `PdfRenderer` and `PdfDocument` |
| `EnhancedPrintDocumentAdapter` | `PrintDocumentAdapter` that feeds the imposed PDF to the system |
| `PrintOptionsSheet` | Compose bottom sheet with all options |
| `EnhancedPrintHelper` | Entry point: `print(...)` and `showOptionsAndPrint(...)` |

## How booklet order works

Pages are padded with blanks to a multiple of 4. For an 8-page document the sheet sides are:

```
side 1 (front): 8 | 1
side 2 (back):  2 | 7
side 3 (front): 6 | 3
side 4 (back):  4 | 5
```

Print double-sided, stack, fold in the middle. A signature size (for example 16) splits
a long document into separate folded bundles.

## Duplex notes

Booklet sheets are landscape, flipped on the short edge. Printers name duplex modes
differently. If the back sides come out upside down, switch the duplex setting in the
system print dialog (long edge vs short edge).

### Printers without automatic duplex (for example Canon PIXMA G3410)

Use the manual passes in the options sheet ("Two-sided printing"):

1. Choose **Manual: fronts** and print. Only the front sides are printed.
2. Take the stack out and put it back in the tray so the blank side is printed next.
   Flip the whole stack over as one piece, do not shuffle the sheets.
3. Choose **Manual: backs** and print the same document with the same options.
4. Fold the stack in the middle.

Backs are printed in reverse order by default (that is what a stack of sheets needs).

**First test (a 4-page PDF, booklet on).** A 4-page booklet is one sheet, so "Reverse back order"
makes no difference here. This test only checks the rotation.
1. Print **Manual: fronts**. Then **Manual: backs** with "Rotate backs 180" **off**.
2. Turn the sheet over using the middle fold line as the hinge: lift the top edge and flip it
   down, like a calendar page. Left edge stays on the left.
3. If the backs come out upside down, turn "Rotate backs 180" **on**. If you turned the sheet
   like a book page (left edge to the right), "Rotate backs 180" **on** is the setting you want.

**Second test (checks the order).** Use the same 4-page PDF with booklet **off**, 1 page per sheet.
Fronts print pages 1, 3. Backs print pages 4, 2. Flip the stack like a book page (left edge to the
right) and keep "Rotate backs 180" off. Page 2 should land behind page 1 and page 4 behind page 3. If page 4 lands behind page 1, turn "Reverse back order" **off**.

Keep the two settings that worked and reuse them. Not tested on a real G3410 yet.

## Limits

- Pages are rasterised (200 dpi) when imposed. Text prints sharp but the output PDF is
  bitmap-based and larger than the source.
- Input is a PDF. Convert other documents to PDF first.
- Live preview of imposed sheets is not included yet.
- The page-order logic is unit tested. The Android and Compose code has been type-checked in part
  but not run on a device yet. Install the debug APK and test with a short PDF before relying on it.

## Build and test

```
./gradlew :library:test          # imposition unit tests
./gradlew :sample:installDebug   # demo app
```

You need the Gradle wrapper: run `gradle wrapper` once, or open the folder in Android Studio.

GitHub Actions builds the sample APK on every push (`.github/workflows/build.yml`). Download it from
the repo's **Actions** tab: open the latest run, scroll to **Artifacts**, tap `sample-debug-apk`.

## Publish the docs site

1. Create a public repo, push this folder.
2. GitHub repo, Settings, Pages, Source: `Deploy from a branch`, branch `main`, folder `/docs`.

## License

MIT
