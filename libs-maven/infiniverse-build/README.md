# Vendored Infiniverse build

`libs-maven/` holds a locally built copy of [Infiniverse](https://github.com/Commoble/infiniverse) (MIT, see
`../INFINIVERSE-LICENSE.txt`) because no 26.1.2 build is published to a public maven yet. It is bundled into the
Nomadic Tents jar with `jarJar`.

The version is `26.1.0.1-nomadictents.1`. The `-nomadictents.1` qualifier marks it as a local build, so it can't be
confused with an upstream release. Maven ordering puts an unknown qualifier after the plain release, so if another mod
bundles an official `26.1.0.1`, NeoForge picks this copy. It is built from the same upstream source, so that is harmless.

## Rebuilding

Base commit: `ffee3363f6f751638a8af190129a46419806f16a` (upstream `main`).
The only changes are build settings, in `infiniverse-26.1.2-build.patch`: NeoForge 26.1.2.130, ModDevGradle
2.0.151, Gradle 9.9.4, foojay resolver 1.0.0. No Java source changes.

```powershell
git clone -c core.longpaths=true https://github.com/Commoble/infiniverse.git
```

```powershell
cd infiniverse; git checkout ffee3363f6f751638a8af190129a46419806f16a; git apply ..\infiniverse-26.1.2-build.patch
```

```powershell
.\gradlew.bat build publish -Pmod_version=26.1.0.1-nomadictents.1
```

Then copy `maven/net/commoble/infiniverse/infiniverse/26.1.0.1-nomadictents.1/` (jar, sources jar, pom, module
and their checksums) into `libs-maven/net/commoble/infiniverse/infiniverse/`, and update `maven-metadata.xml`.

When upstream publishes a 26.1 build, remove `libs-maven/` and the vendored repository block in `build.gradle`,
and depend on the published artifact instead.
