# Ice Cream House Manager V24 — Checkout, Print, Manual Sync and Delete Fix

Android owner/staff billing app with menu management, editable checkout, receipts, sales/expense reports, and Google Drive folder-based sync.

## V19 OAuth changes
- Replaces Google Play services authorization with AppAuth external-browser authorization using PKCE.
- Uses the existing Android OAuth client ID; no purchased domain or Web OAuth client is intended for this approach.
- Keeps the Drive API folder browser and existing file-based sync behavior.
- Adds refresh-token support so Drive access can renew after the short-lived access token expires.

## Required before build
Edit root `gradle.properties` and set `driveOAuthClientId` to the full existing Android OAuth client ID. Then follow `DRIVE_API_FOLDER_PICKER_SETUP.md` to enable Custom URI scheme in the Android OAuth client if that option is available.

## Status
Source ZIP prepared for GitHub Actions. It has not yet been built in this environment or tested on an Amazon Fire HD 10. Treat it as a test build, not a verified fix.


## Version 20.0 OAuth prompt fix

Fixed the AppAuth browser authorization startup error by setting Google OAuth `prompt=consent` with `AuthorizationRequest.Builder.setPrompt("consent")`, rather than passing it as an additional parameter. `access_type=offline` remains an additional parameter. App versionCode is 20. Rebuild with the existing Android OAuth client ID configured in `gradle.properties`; no client secret or credentials JSON is needed. This source patch addresses the reported startup exception but has not been built or tested on the Fire tablet in this environment.


Version 21 fix: thermal receipt subtotal, discount, and total labels now use ASCII `Rs.` instead of the unsupported Unicode Indian rupee symbol. Some ESC/POS printers render the UTF-8 rupee glyph as CJK-looking characters and corrupt adjacent digits. Item amounts and all bill calculations are unchanged. App versionCode is 21.


# V22 changes (based on the uploaded V21 source)
- Thermal print now receives an immutable copy of the completed bill lines before the working cart is cleared. This prevents the asynchronous Bluetooth print thread from seeing an emptied cart.
- Checkout includes an **ADD MORE ITEMS** action that returns to the billing categories without clearing the current cart.
- Deleting a menu item or empty category immediately starts a Drive sync when Drive is connected; otherwise the app marks sync pending and explains that a manual sync is needed.
- Google Drive page includes **VERIFY DRIVE BACKUP**. Restore now validates the JSON structure and shows category, item, bill and line counts before asking permission to replace local data.
- Version code/name updated to 22 / 22.0.

Build this source with GitHub Actions. It has not been compiled or tested on a physical printer or tablet in this environment.


## Version 23
- Combines the Version 22 checkout improvements: add more items from checkout without losing the cart, and print from a stable bill-line snapshot after checkout.
- Keeps Version 22 manual menu sync and item/category deletion fixes. Menu edits remain local until the user manually syncs shop data to Drive.
- Default menu catalog is seeded only on first database creation, so deleted defaults do not reappear on app restart.


## Version 24
- Version number incremented to 24; app versionCode is 24 and versionName is 24.0-checkout-print-add-items-manual-sync-delete-fix.
- Carries forward the Version 23 features: stable bill-line snapshot for checkout printing, ADD MORE ITEMS without clearing the cart, manual-only menu sync, and permanent menu item deletion.
