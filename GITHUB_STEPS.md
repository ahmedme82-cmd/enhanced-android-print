# Put this project on GitHub (web page, no tools needed)

You need a computer browser for steps 4 to 5 (phone browsers cannot upload whole folders).

1. Unzip `enhanced-android-print.zip`. You get a folder `enhanced-android-print/`.
2. Go to https://github.com/new (signed in as ahmedme82-cmd).
3. Repository name: `enhanced-android-print`. Choose **Public**. Leave "Add a README", .gitignore and
   license **unchecked** (the project already has them). Click **Create repository**.
4. On the new empty repo page, click **uploading an existing file**.
5. Open the unzipped folder, select everything INSIDE it, and drag it into the browser page:
   `README.md`, `GITHUB_STEPS.md`, `LICENSE`, `docs`, `library`, `sample`, `build.gradle.kts`,
   `settings.gradle.kts`, `gradle.properties`, `.gitignore`, `.github`.
   Names that start with a dot (`.gitignore`, `.github`) are hidden by many file managers.
   Turn on "show hidden files" first (Windows: View, Show, Hidden items. Mac: Cmd+Shift+. ).
6. Wait for the upload to finish, write a commit message such as "Initial commit", click **Commit changes**.
7. Check the workflow landed: open the repo, you should see a `.github/workflows/build.yml` file.
   If `.github` is missing, add it by hand: **Add file**, **Create new file**, type
   `.github/workflows/build.yml` in the name box (typing the slashes makes the folders), paste the
   contents of `build.yml`, click **Commit changes**.
8. Build the APK: open the **Actions** tab. The first run starts by itself after your commit
   (if not: pick "Build debug APK" on the left, **Run workflow**). Wait about 5 to 10 minutes.
   Open the finished run, scroll to **Artifacts**, tap `sample-debug-apk`. You get a zip with the APK inside.
   If the run is red, open it, tap the failed step, and send me the last 30 lines of the log.
9. Enable the docs site: repo **Settings**, **Pages**, Source: **Deploy from a branch**,
   Branch: `main`, folder `/docs`, **Save**. After a minute the site is at
   https://ahmedme82-cmd.github.io/enhanced-android-print/
