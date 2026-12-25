# AppKira

## Releases

Raise `versionCode` and `versionName` in `app/build.gradle.kts`, merge to `main`, then push the matching tag:

```
git tag v1.0 && git push origin v1.0
```

The [release workflow](.github/workflows/release.yml) builds the signed APK and creates the GitHub release. The signing
secrets it needs are listed at the top of that file.
