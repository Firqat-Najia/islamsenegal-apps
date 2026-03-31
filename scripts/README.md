# Islam Sénégal — Play Store Scripts

## Setup

1. **Place service account credentials** at:
   ```
   IslamSenegalKMP/credentials/play-store-service-account.json
   ```
   (Same service account as other projects, but needs access granted to `com.islam.senegal` — see **Granting API Access** section below)

2. **Install dependencies** (same as other projects):
   ```bash
   cd /Users/omardoucoure/Documents/OmApps
   pip3 install -r scripts/requirements-playstore.txt
   ```

## Scripts

### Update Store Listing (descriptions)
```bash
cd /Users/omardoucoure/Documents/OmApps/IslamSenegalKMP
python3 scripts/update-playstore-listing.py
```
Updates title, short description, full description for `fr-FR` and `en-US`.

### Upload AAB
```bash
# Build first
JAVA_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home" \
  ./gradlew :composeApp:bundleRelease

# Upload to internal testing
python3 scripts/upload-playstore.py internal

# Upload to production (full rollout)
python3 scripts/upload-playstore.py production

# Upload to production (10% staged rollout)
python3 scripts/upload-playstore.py production 0.1
```

## Granting API Access

> **Note:** The old "Setup → API access" section no longer exists in the new Play Console UI.

The correct flow in the new Play Console:

1. Go to Play Console (account home — no specific app selected)
2. Left sidebar: **Utilisateurs et autorisations** (Users and permissions)
3. Click **Inviter de nouveaux utilisateurs** (Invite new users)
4. Enter the service account email — found in `credentials/play-store-service-account.json` as `client_email`
   (looks like `something@something.iam.gserviceaccount.com`)
5. Under app permissions, add `com.islam.senegal` and grant: **Releases** → view + manage

Direct URL: `https://play.google.com/console/developers/6397304776339443509/users-and-permissions`
