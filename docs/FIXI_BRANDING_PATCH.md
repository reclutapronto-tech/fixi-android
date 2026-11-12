# FIXI official identity patch

Applied the five source changes from the user-provided
`D:/Downloads/Fixi-Android-Completo-Con-Parche.zip` onto the current application.
The partial snapshots were not copied over the project. Session fixes, semantic
test selectors, Gradle configuration and API integrations were preserved.

The ZIP referenced `FixoraTheme.primaryOnSurface` without defining it and omitted
its import in WorkshopExperience. Added the missing composable color property
using the ZIP's own light/dark tokens and the active Material surface luminance,
and added the import. Legacy appearance preferences now resolve to the single
official identity; system/light/dark modes remain available.

Local verification: debug unit tests and production QA application/test APK
assembly passed. The preference test was updated to assert legacy-brand migration
instead of retaining alternative palettes. Release version is 4.0.4, code 5.
Release signing remains in GitHub Actions; no signing secrets are stored here.
