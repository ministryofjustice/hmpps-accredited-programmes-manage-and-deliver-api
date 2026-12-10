# How to Add a Feature Flag

Feature flags are served by [Flipt](https://www.flipt.io/) from
[hmpps-feature-flags](https://github.com/ministryofjustice/hmpps-feature-flags), in the `accredited-programmes-community`
namespace. Each environment has its own flags in `flags/<env>/accredited-programmes-community/features.yml`.

## 1. Create the flag in Flipt

Add the flag to each environment:

- **Dev and preprod**: create it in the Flipt UI ([dev](https://feature-toggles-dev.hmpps.service.justice.gov.uk/),
  [preprod](https://feature-toggles-preprod.hmpps.service.justice.gov.uk/)). Changes are committed to the repo for you.
- **Prod**: the UI is read-only, so add it to `flags/prod/accredited-programmes-community/features.yml`, run
  `make flags-lint` and raise a PR. Our namespace is self-service, so the PR is approved automatically.

```yaml
flags:
    - key: example-feature
      name: example-feature
      type: BOOLEAN_FLAG_TYPE
      description: What the flag controls
      enabled: false
```

## 2. Add it to `FeatureFlag`

The key must match the key in Flipt:

```kotlin
enum class FeatureFlag(val key: String) {
  EXAMPLE_FEATURE("example-feature"),
}
```

## 3. Check it with `FeatureFlagService`

```kotlin
if (featureFlagService.isEnabled(FeatureFlag.EXAMPLE_FEATURE)) {
  performOptionalOperation()
}
```

A flag that can't be evaluated is treated as disabled. That includes a flag missing from an environment, and every
flag when running locally or in tests, because `FLIPT_URL` is only set in `helm_deploy/values-<env>.yaml`. To use the
dev flags locally, set `FLIPT_URL` to `https://feature-toggles-dev.hmpps.service.justice.gov.uk`.

The app refreshes flags in the background, so turning a flag on or off doesn't need a deployment.

## 4. Test both states

`IntegrationTestBase` spies on `featureFlagService`, so turn a flag on in an integration test with:

```kotlin
whenever(featureFlagService.isEnabled(FeatureFlag.EXAMPLE_FEATURE)).thenReturn(true)
```

In unit tests, stub the mock: `every { featureFlagService.isEnabled(FeatureFlag.EXAMPLE_FEATURE) } returns true`.

## 5. Remove the flag when it's no longer needed

Create a tech debt JIRA ticket to remove the flag once it's fully rolled out. Remove it from the code and deploy before
deleting it from Flipt: code that still checks a deleted flag sees it as disabled and switches the feature off. Flags
can't be deleted in the Flipt UI, so delete them with a PR to hmpps-feature-flags.
