# ds-mobile

A design system for Compose Multiplatform apps, foundation only, no Material: themes generated from
the TOML of its web half, [ds-web](https://github.com/partwright/ds-web), a set of widgets named as
the web components are, a desktop reference app with golden screenshots of every widget in every
theme, a detekt lint that keeps raw colours, `dp` literals and Material out of an app, and a gate
that holds the apps' Kotlin, AGP, Gradle and Compose versions together. Its style is hairlines
instead of cards, inversion for selection, words instead of icons on buttons, and one density
setting that scales every dp.

It is built for a few Android apps in one personal monorepo, so it is opinionated and small. Pieces
worth reading on their own: the emitter path from TOML to Kotlin themes, the privacy rule every
interactive widget reports by (no typed text, label or value in an analytics event), and
[docs/read-or-operated.html](docs/read-or-operated.html), the style set beside Apple's and Google's
guidelines.

## Using it

- **Releases**: each tag on GitHub, with `ds-mobile-X.Y.Z-copy.tar.gz`, the library and its lint as
  sources with the themes already written as Kotlin; it builds with a JDK and the Android SDK.
  Unpack it as `vendor/ds-mobile`, `includeBuild("vendor/ds-mobile")` in `settings.gradle.kts`,
  depend on `ink.partwright:ds`. Check it against the release's `SHA256SUMS`.
- **From a tag**: copy [scripts/vendor-ds-mobile.sh](scripts/vendor-ds-mobile.sh) into your app and
  pin `tag = "vX.Y.Z"` in `ds-mobile.toml`; it clones both halves over HTTPS.
  [docs/consuming.md](docs/consuming.md) has what an app sets.
- **The reference**: `./gradlew :reference:run` (JDK 21, node for the web half's emitter).

[CHANGELOG.md](CHANGELOG.md) has the versions, [docs/releasing.md](docs/releasing.md) how one is
made, [docs/goal.md](docs/goal.md) where it is going.

## Licence

Apache-2.0 ([LICENSE](LICENSE)). The bundled Inter and JetBrains Mono cuts are under the SIL Open
Font License 1.1; [NOTICE](NOTICE) lists every third-party work and its licence.
