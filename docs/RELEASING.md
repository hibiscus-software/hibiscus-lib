# Releasing

A release is a pushed `vX.Y.Z` tag, where `X.Y.Z` is `mod_version` in `gradle.properties` (for example `v1.5.0`). It
ships every Minecraft version in `stonecutter.json` (see [VERSIONS.md](VERSIONS.md)).
`.github/workflows/release.yml` builds that commit for each of them, runs the game tests and then:

1. publishes a GitHub Release, "Hibiscus Lib X.Y.Z", with each Minecraft version's two jars and the version's section
   of `CHANGELOG.md` as its notes;
2. publishes the jars, with sources (and the API's Javadoc), to **GitHub Packages**, the Maven repository Hibiscus
   Teams and Hibiscus Quests depend on (see [DEPENDING.md](DEPENDING.md));
3. in its `curseforge` jobs, one per Minecraft version, uploads that version's mod jar and the same notes to
   CurseForge.

`build.yml` runs the same build and game tests on every push, so a release shouldn't be the first place a failure
shows up.

## Minecraft versions

Every supported Minecraft version is built from `main` (one `src/` tree, with Stonecutter comments where the versions
differ; see [VERSIONS.md](VERSIONS.md)), so each release ships the same changes on all of them: 1.5.0 for 26.3 has
what 1.5.0 for 26.4 has. Each jar carries its Minecraft version: `hibiscuslib-1.5.0+26.3.jar`,
`hibiscuslib-1.5.0+26.4.jar`.

Releases up to 1.4.1 were tagged per Minecraft version (`v1.4.1+26.3`), from a branch per version.

Hibiscus Teams and Hibiscus Quests depend on the Hibiscus Lib build for their own Minecraft version (`+26.3`,
`+26.4`).

## The two jars

Each Minecraft version (`MC`) gets two:

- `hibiscuslib-X.Y.Z+MC.jar` is the mod, versioned by `mod_version` plus the Minecraft version. Players install it
  (Hibiscus Teams and Hibiscus Quests require it). It goes on the GitHub Release, GitHub Packages and CurseForge.
- `hibiscuslib-api-A.B.C+MC.jar` is the Teams API on its own (see [API.md](API.md)), versioned by
  `HibiscusLibApi.API_VERSION` plus the Minecraft version. Mods that only need the Teams API compile against it; players
  don't install it, since the mod jar contains its classes. It goes on the GitHub Release and GitHub Packages, never on
  CurseForge.

If the API changed, raise `API_VERSION` (and its `MAJOR` / `MINOR` / `PATCH` constants) before the release, following
the API's own semantic versioning; if it didn't, the release attaches the same API version as the last one. Once
1.0.0 is out the API only grows: new default methods and types are a minor bump, and nothing is changed or removed
without a major one.

## Cutting a release

Do this on `main`, with the vcs version (26.3) active.

1. Pick the version from the rules at the top of `CHANGELOG.md` (the Unreleased section suggests one).
2. In `CHANGELOG.md`:
   - rename `## [Unreleased]` to `## [X.Y.Z] - YYYY-MM-DD` and delete its "Suggested version" line;
   - add a new, empty `## [Unreleased]` above it;
   - at the bottom, point `[Unreleased]` at `https://github.com/hibiscus-software/hibiscus-lib/compare/vX.Y.Z...HEAD`,
     and add `[X.Y.Z]: https://github.com/hibiscus-software/hibiscus-lib/compare/vPREVIOUS...vX.Y.Z`, where
     `vPREVIOUS` is the previous release's tag (`v1.4.1+26.3` for the first release after 1.4.1).
3. Set `mod_version=X.Y.Z` in `gradle.properties`.
4. Check it all before tagging:

   ```sh
   bash .github/scripts/release-notes.sh X.Y.Z   # the same checks release.yml runs; writes release-notes.md
   ./gradlew build runGameTestServer           # every Minecraft version
   ./gradlew runScreenshotClient               # optional: look over the GUI at every scale, on each version
   ```

   Each `versions/<MC>/build/libs` should then have `hibiscuslib-X.Y.Z+MC.jar` and `hibiscuslib-api-A.B.C+MC.jar`.

5. Commit ("Release X.Y.Z"), then tag and push `main` and the tag:

   ```sh
   git tag -a vX.Y.Z -m "Hibiscus Lib X.Y.Z"
   git push origin main vX.Y.Z
   ```

6. Watch the Release run on the Actions tab. When it's green, the release is on the Releases page with every jar, the
   packages are under the repository's Packages, and (once CurseForge has approved them) the mod jars are on
   CurseForge.

A tag with a pre-release part (`v1.5.0-beta.1`, with `mod_version=1.5.0-beta.1`) is published as a pre-release
(and beta files on CurseForge). Full releases are marked "Latest" on GitHub.

## GitHub Packages

The `Publish to GitHub Packages` step runs each Minecraft version's publish tasks
(`:MC:publishMavenJavaPublicationToGitHubPackagesRepository`, and the API's) with the workflow's own `GITHUB_TOKEN`
(the workflow has `packages: write`), so it needs no secret. It publishes to
`https://maven.pkg.github.com/hibiscus-software/hibiscus-lib`:

- `software.hibiscus.hibiscuslib:hibiscuslib:X.Y.Z+MC` (with `-sources`), for each Minecraft version
- `software.hibiscus.hibiscuslib:hibiscuslib-api:A.B.C+MC` (with `-sources` and `-javadoc`), for each Minecraft version

The POMs list no dependencies (consumers have Minecraft and NeoForge already) and there's no Gradle module metadata.

A Minecraft version's API is only published when the previous release tag didn't already publish the same
`API_VERSION` for that Minecraft version (a Minecraft version added since then gets its first). A release that leaves
the API alone (like 1.1.0, which only changed the toolkit) publishes the mod and keeps pointing API users at the
existing `hibiscuslib-api` version.

Maven packages take their access from this repository: there are no per-package access settings to grant (the
package's settings page only offers deleting it and managing versions). Hibiscus Teams' and Hibiscus Quests' workflows
read the packages with the `HIBISCUS_PACKAGES_TOKEN` organisation secret (a classic token with `read:packages`), as
[DEPENDING.md](DEPENDING.md) describes.

GitHub Packages never replaces a published version. If a release run fails after this step, publish the fix as a new
version rather than moving the tag; if it failed before it, see below.

## CurseForge

The upload is `.github/scripts/curseforge_upload.py`, run once per Minecraft version. It sends that version's mod jar
and the version's changelog section, the display name "Hibiscus Lib X.Y.Z+MC", the game versions (the jar's Minecraft
version, NeoForge, Java 25, Client and Server), `jei` as an optional dependency, and the file type: release, or
beta / alpha for a pre-release.

It needs:

- the project's numeric id in the `CURSEFORGE_PROJECT_ID` repository **variable** (Settings → Secrets and variables →
  Actions → Variables). Until it's set the `curseforge` jobs are skipped, so releases work before the CurseForge project
  exists;
- a CurseForge upload API token in the `CURSEFORGE_TOKEN` repository **secret**. Make the token at
  authors.curseforge.com (account settings, API tokens), then run
  `gh secret set CURSEFORGE_TOKEN -R hibiscus-software/hibiscus-lib` and paste it in. Don't commit it or put it
  anywhere else.

To check the metadata without uploading, run the script with `--dry-run` and the token in `CURSEFORGE_TOKEN` (the
arguments are in release.yml and at the top of the script).

## If the release run fails

If only a `curseforge` job failed (a bad token, CurseForge down, an unknown game version), everything else is
already out: fix the cause and use **Re-run failed jobs** on the run, which retries only the Minecraft versions that
failed.

If the run failed before **Publish GitHub Release**, the tag is pushed but nothing is published. Fix the problem,
commit, then move the tag:

```sh
git push origin :refs/tags/vX.Y.Z
git tag -f -a vX.Y.Z -m "Hibiscus Lib X.Y.Z"
git push origin vX.Y.Z
```

If it failed after the GitHub Release but before or during **Publish to GitHub Packages**, run that step's command
locally against the tagged commit (with a token that has `write:packages` in `GITHUB_TOKEN` and your user name in
`GITHUB_ACTOR`), or delete the release and tag and run it again.
